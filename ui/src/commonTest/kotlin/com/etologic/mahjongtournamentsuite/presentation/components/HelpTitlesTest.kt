package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.ui.text.font.FontWeight
import kotlin.test.Test
import kotlin.test.assertEquals

class HelpTitlesTest {

    private fun boldParts(text: String): List<String> {
        val annotated = boldHelpTitles(text)
        assertEquals(text, annotated.text)
        return annotated.spanStyles.filter { it.item.fontWeight == FontWeight.Bold }.map { annotated.text.substring(it.start, it.end) }
    }

    @Test
    fun theLabelOfEachBulletLineGoesInBold() {
        val text = "• Follow the clock: open from Start.\n• Open: always.\n• Closed: nobody.\n\nA manual mode stays: until you change it."
        assertEquals(listOf("Follow the clock:", "Open:", "Closed:"), boldParts(text))
    }

    @Test
    fun theLabelEndsAtTheFirstColon() {
        assertEquals(listOf("Selon l'horloge :"), boldParts("• Selon l'horloge : de 10:00 à 11:00."))
    }

    @Test
    fun theFirstLineOfAParagraphWithMoreLinesIsItsTitle() {
        val text = "Status (In play / Completed)\nThe same mark.\n\nHand entry\n• Like the round: uses the round.\n\nA single line paragraph."
        assertEquals(listOf("Status (In play / Completed)", "Hand entry", "Like the round:"), boldParts(text))
    }

    @Test
    fun linesWithoutBulletOrLabelStayPlain() {
        assertEquals(emptyList(), boldParts("• no label here\n• : empty label"))
    }
}
