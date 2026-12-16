package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.presentation.screenshots.AdminFrame
import com.etologic.mahjongtournamentsuite.presentation.screenshots.adminModules
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The QR control (docs/table-qr.md): the "QR" button of the tournament opens it, it chooses the theme of the projection,
 * and the projection opens from here, one or several.
 */
@OptIn(ExperimentalTestApi::class)
class TableQrControlScreenUiTest {
    @BeforeTest
    fun reset() = TableQrDisplayLink.reset()

    private fun run(link: String? = LINK, test: androidx.compose.ui.test.ComposeUiTest.(opened: MutableList<Boolean>) -> Unit) {
        val opened = mutableListOf<Boolean>()
        runComposeUiTest {
            setContent {
                AdminFrame({ adminModules() }, dark = false) {
                    TableQrControlScreen(tournamentName = "Madrid Open", link = link, onOpenProjection = { opened += it }, onBack = {})
                }
            }
            waitForIdle()
            test(opened)
        }
    }

    @Test
    fun withNoProjectionItOffersToOpenOneInLight() = run { opened ->
        onNodeWithTag("table_qr_control_not_open").assertExists()
        onNodeWithTag("table_qr_theme_light").assertIsSelected()
        onAllNodesWithText("Open projection").onFirst().performClick()
        waitForIdle()
        assertEquals(listOf(false), opened)
    }

    @Test
    fun theChosenThemeIsTheOneTheProjectionOpensWith() = run { opened ->
        onNodeWithTag("table_qr_theme_dark").performClick()
        waitForIdle()
        onNodeWithTag("table_qr_theme_dark").assertIsSelected()
        onNodeWithTag("table_qr_open_projection").performClick()
        waitForIdle()
        assertEquals(listOf(true), opened)
    }

    @Test
    fun withAProjectionOpenItOpensAnotherOneAndTheThemeChangesItAtOnce() = run { opened ->
        TableQrDisplayLink.opened(LINK, dark = false)
        waitForIdle()
        assertEquals(0, onAllNodesWithTag("table_qr_control_not_open").fetchSemanticsNodes().size)
        assertEquals(1, onAllNodesWithText("Open another projection").fetchSemanticsNodes().size)
        onNodeWithTag("table_qr_theme_dark").performClick()
        waitForIdle()
        assertEquals(true, TableQrDisplayLink.dark.value[LINK])
        assertEquals(emptyList(), opened)
        onNodeWithTag("table_qr_open_projection").performClick()
        waitForIdle()
        assertEquals(listOf(true), opened)
    }

    @Test
    fun aClosedProjectionGoesBackToOpenProjection() = run { _ ->
        TableQrDisplayLink.opened(LINK, dark = false)
        waitForIdle()
        TableQrDisplayLink.closed(LINK)
        waitForIdle()
        onNodeWithTag("table_qr_control_not_open").assertExists()
    }

    @Test
    fun whileTheTournamentLoadsNothingOpens() = run(link = null) { opened ->
        onNodeWithTag("table_qr_open_projection").performClick()
        waitForIdle()
        assertEquals(emptyList(), opened)
    }

    private companion object {
        const val LINK = "https://mts.mahjongmadrid.com/madridopen/my-table"
    }
}
