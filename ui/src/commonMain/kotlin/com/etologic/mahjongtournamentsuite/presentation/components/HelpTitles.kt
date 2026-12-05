package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsEmphasizedWeight

/**
 * A help text with titles in bold:
 * - The label of each bullet line, up to and including its first ":", as "Open:" in "• Open: the players add hands".
 * - The title of each paragraph: its first line, when it is not a bullet and more lines follow it.
 * Paragraphs are separated by an empty line. Every other line stays as it is.
 */
fun boldHelpTitles(text: String): AnnotatedString = buildAnnotatedString {
    val lines = text.split('\n')
    lines.forEachIndexed { index, line ->
        if (index > 0) append('\n')
        val colon = line.indexOf(':')
        val startsParagraph = index == 0 || lines[index - 1].isBlank()
        val hasMoreLines = index + 1 < lines.size && lines[index + 1].isNotBlank()
        when {
            line.startsWith(BULLET) && colon > BULLET.length -> {
                append(BULLET)
                withStyle(BOLD) { append(line.substring(BULLET.length, colon + 1)) }
                append(line.substring(colon + 1))
            }
            startsParagraph && hasMoreLines && !line.startsWith(BULLET) -> withStyle(BOLD) { append(line) }
            else -> append(line)
        }
    }
}

private const val BULLET = "• "
private val BOLD = SpanStyle(fontWeight = MtsEmphasizedWeight)
