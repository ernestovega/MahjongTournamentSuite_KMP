package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The "QR" button of the tournament opens a menu with the theme of the window: light or dark (docs/table-qr.md). With
 * the window already open, the choice changes its theme and opens no other window.
 */
@OptIn(ExperimentalTestApi::class)
class TableQrTopBarButtonUiTest {
    @BeforeTest
    fun reset() = TableQrDisplayLink.reset()

    private fun opens(itemTag: String): List<Boolean> {
        val opened = mutableListOf<Boolean>()
        runComposeUiTest {
            setContent { MtsTheme(useDarkTheme = false) { TableQrTopBarButton(LINK, enabled = true) { opened += it } } }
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

    @Test
    fun withTheWindowOpenTheChoiceChangesItsTheme() {
        TableQrDisplayLink.opened(LINK, dark = false)
        assertEquals(emptyList(), opens("table_qr_show_dark"))
        assertEquals(true, TableQrDisplayLink.dark.value[LINK])
        assertEquals(emptyList(), opens("table_qr_show_light"))
        assertEquals(false, TableQrDisplayLink.dark.value[LINK])
    }

    @Test
    fun anotherWindowOpensWithTheThemeOfTheOpenOne() {
        TableQrDisplayLink.opened(LINK, dark = true)
        assertEquals(listOf(true), opens("table_qr_open_another"))
    }

    @Test
    fun withoutAWindowThereIsNoOtherToOpen() {
        val opened = mutableListOf<Boolean>()
        runComposeUiTest {
            setContent { MtsTheme(useDarkTheme = false) { TableQrTopBarButton(LINK, enabled = true) { opened += it } } }
            onNodeWithTag("table_qr_show").performClick()
            waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag("table_qr_show_dark").fetchSemanticsNodes().isNotEmpty() }
            assertEquals(0, onAllNodesWithTag("table_qr_open_another").fetchSemanticsNodes().size)
        }
    }

    @Test
    fun aClosedWindowOpensAgain() {
        TableQrDisplayLink.opened(LINK, dark = false)
        TableQrDisplayLink.closed(LINK)
        assertEquals(listOf(true), opens("table_qr_show_dark"))
    }

    private companion object {
        const val LINK = "https://mts.example/open/my-table"
    }
}
