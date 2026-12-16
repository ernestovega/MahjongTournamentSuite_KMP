package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.screenshots.findUnreachableContent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The check that every screenshot runs (Ernesto, 12-dic-2026): content cut by a dialog, a box or the window with no
 * scroll to reach it fails; a list that scrolls, a menu and a row that scrolls sideways pass.
 */
@OptIn(ExperimentalTestApi::class)
class UxAuditUiTest {
    private fun findings(width: Int = 400, height: Int = 600, content: @Composable () -> Unit) = runDesktopComposeUiTestResult(width, height, content)

    private fun runDesktopComposeUiTestResult(width: Int, height: Int, content: @Composable () -> Unit): List<String> {
        var labels = emptyList<String>()
        runDesktopComposeUiTest(width, height) {
            setContent { MtsTheme { content() } }
            waitForIdle()
            labels = findUnreachableContent().map { it.label }
        }
        return labels
    }

    @Composable
    private fun Rows(count: Int) = repeat(count) { Text("Row $it", Modifier.height(40.dp)) }

    @Test
    fun aBoxThatCutsItsListWithoutAScrollIsFound() {
        val found = findings { Column(Modifier.heightIn(max = 200.dp).clipToBounds()) { Rows(10) } }
        assertTrue("Row 9" in found, "$found")
        assertTrue("Row 0" !in found, "$found")
    }

    @Test
    fun theSameListWithAScrollPasses() {
        assertEquals(emptyList(), findings { Column(Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState())) { Rows(10) } })
    }

    @Test
    fun aLazyListPasses() {
        assertEquals(emptyList(), findings { LazyColumn(Modifier.height(200.dp)) { items(30) { Text("Row $it", Modifier.height(40.dp)) } } })
    }

    @Test
    fun aDialogTallerThanTheWindowWithoutAScrollIsFound() {
        val found = findings(height = 400) { Dialog(onDismissRequest = {}) { Column { Rows(20) } } }
        assertTrue(found.any { it.startsWith("Row 1") }, "$found")
    }

    @Test
    fun aDialogThatScrollsPasses() {
        assertEquals(emptyList(), findings(height = 400) { Dialog(onDismissRequest = {}) { Column(Modifier.verticalScroll(rememberScrollState())) { Rows(20) } } })
    }

    @Test
    fun aLongMenuPassesBecauseItScrolls() {
        val found = findings(height = 400) {
            Box {
                DropdownMenu(expanded = true, onDismissRequest = {}) {
                    repeat(30) { DropdownMenuItem(text = { Text("Option $it") }, onClick = {}) }
                }
            }
        }
        assertEquals(emptyList(), found)
    }

    @Test
    fun aRowCutAtTheSideIsFoundAndOneThatScrollsSidewaysPasses() {
        val cut = findings { Row(Modifier.width(200.dp).clipToBounds()) { repeat(6) { Text("Cell $it", Modifier.width(80.dp)) } } }
        assertTrue("Cell 5" in cut, "$cut")
        val scrolls = findings { Row(Modifier.width(200.dp).horizontalScroll(rememberScrollState())) { repeat(6) { Text("Cell $it", Modifier.width(80.dp)) } } }
        assertEquals(emptyList(), scrolls)
    }

    @Test
    fun aDateThatEndsWithAnEllipsisIsFound() {
        val found = findings {
            Text("May 16, 2026 - May 17, 2026", Modifier.width(90.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        assertEquals(listOf("May 16, 2026 - May 17, 2026"), found)
    }

    @Test
    fun aNameThatEndsWithAnEllipsisBeforeAnyNumberPasses() {
        assertEquals(emptyList(), findings { Text("Bartholomew Montgomery-Smithson", Modifier.width(90.dp), maxLines = 1, overflow = TextOverflow.Ellipsis) })
    }

    @Test
    fun aWordBrokenInTwoLinesIsFoundUpToThirteenLetters() {
        // "Registrations" (13 letters) on a box narrower than the word breaks in the middle (UX review 13-dic-2026).
        assertEquals(listOf("Registrations"), findings { Text("Registrations", Modifier.width(60.dp)) })
    }

    @Test
    fun wordsThatWrapBetweenThemPassAndALongerCompoundMayBreak() {
        assertEquals(emptyList(), findings { Text("Total of the round", Modifier.width(60.dp)) })
        assertEquals(emptyList(), findings { Text("Turnierverwaltungen", Modifier.width(60.dp)) })
    }
}
