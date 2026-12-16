package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.screenshots.UnevenSeparator
import com.etologic.mahjongtournamentsuite.screenshots.findUnevenSeparators
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The separator check of every screenshot (Ernesto, 14-dic-2026: the space around a separator is always symmetric): a
 * divider with more room on one side is found, one in the middle passes.
 */
@OptIn(ExperimentalTestApi::class)
class SeparatorAuditUiTest {
    private fun findings(content: @Composable () -> Unit): List<UnevenSeparator> {
        var found = emptyList<UnevenSeparator>()
        runDesktopComposeUiTest(400, 400) {
            setContent { MtsTheme { Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) { content() } } }
            waitForIdle()
            found = findUnevenSeparators()
        }
        return found
    }

    @Composable
    private fun Between(above: Dp, below: Dp, section: Boolean) {
        Text("Above")
        Spacer(Modifier.height(above))
        if (section) MtsSectionDivider() else MtsDivider()
        Spacer(Modifier.height(below))
        Text("Below")
    }

    @Test
    fun aSeparatorWithMoreRoomBelowIsFound() {
        val found = findings { Between(above = 4.dp, below = 24.dp, section = true) }
        assertEquals(listOf("\"Above\" | \"Below\" (separator not centred)"), found.map { it.key })
        assertTrue(found.single().spaceBelowDp > found.single().spaceAboveDp + 10f, "${found.single()}")
    }

    @Test
    fun aListDividerWithMoreRoomAboveIsFound() {
        assertEquals(1, findings { Between(above = 24.dp, below = 4.dp, section = false) }.size)
    }

    @Test
    fun aSeparatorInTheMiddlePasses() {
        assertEquals(emptyList(), findings { Between(above = 12.dp, below = 12.dp, section = true) })
        assertEquals(emptyList(), findings { Between(above = 8.dp, below = 8.dp, section = false) })
    }

    @Test
    fun aSeparatorWithNothingOnOneSideIsNotCompared() {
        val found =
            findings {
                Text("Above")
                MtsDivider()
            }
        assertEquals(emptyList(), found)
    }

    @Test
    fun aSeparatorUnderAPanelIsNotCompared() {
        val found =
            findings {
                Box(Modifier.fillMaxSize()) {
                    Column { Between(above = 4.dp, below = 24.dp, section = false) }
                    Box(Modifier.matchParentSize().background(MaterialTheme.colorScheme.surfaceVariant))
                }
            }
        assertEquals(emptyList(), found)
    }

    @Test
    fun aHighlightedRowBesideTheLineIsNotCompared() {
        val found =
            findings {
                Text("Above")
                Spacer(Modifier.height(4.dp))
                MtsDivider()
                Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.secondaryContainer)) {
                    Spacer(Modifier.height(24.dp))
                    Text("Below")
                }
            }
        assertEquals(emptyList(), found)
    }

    @Test
    fun lettersWithoutDescendersAboveTheLinePass() {
        // "Mo" has no descender and "Ý" has an accent: the line boxes are 8 dp away on both sides, the ink is not.
        val found =
            findings {
                Text("Mo", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                MtsDivider()
                Spacer(Modifier.height(8.dp))
                Text("Ýy", style = MaterialTheme.typography.bodySmall)
            }
        assertEquals(emptyList(), found)
    }

    @Test
    fun aTextFieldCloserToTheLineThanTheTitleBelowIsFound() {
        // A field ends at its drawn border, with no room of letters under it (Ernesto, 16-dic-2026: "aquí falta aire").
        val found =
            findings {
                OutlinedTextField("Around 19:00", {}, Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                MtsDivider()
                Spacer(Modifier.height(10.dp))
                Text("Next question")
            }
        assertEquals(listOf("\"[field] Around 19:00\" | \"Next question\" (separator not centred)"), found.map { it.key })
    }

    @Test
    fun aTitledDividerWithMoreRoomBelowIsFound() {
        val found =
            findings {
                Text("Above")
                MtsTitledDivider("Section")
                Spacer(Modifier.height(24.dp))
                Text("Below")
            }
        assertEquals(listOf("\"Above\" | \"Below\" (separator not centred)"), found.map { it.key })
    }
}
