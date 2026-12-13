package com.etologic.mahjongtournamentsuite.presentation.components

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A text field of several lines types a tab on Tab, so the keyboard cannot leave it (UX review, tanda 4, 13-dic-2026).
 * Every Material text field is of one line (`singleLine = true`), read only, or has `Modifier.tabMovesFocus()`.
 * [MtsOutlinedTextField] already does it by itself.
 */
class MultiLineFieldTabConventionTest {
    private fun sourceFiles(): List<File> = listOf("designsystem", "ui", "adminApp", "playerApp", "suite")
        .map { File("../$it/src") }
        .filter { it.exists() }
        .flatMap { root ->
            root.walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .filterNot { file -> file.path.split(File.separatorChar).any { it.endsWith("Test") || it == "test" } }
                .toList()
        }

    @Test
    fun theTestFindsTheSources() {
        assertTrue(sourceFiles().size > 100, "The scan found ${sourceFiles().size} files in ${File(".").absolutePath}.")
    }

    @Test
    fun everyFieldOfSeveralLinesLeavesWithTab() {
        val call = Regex("""(?<![\w.])(OutlinedTextField|TextField)\(""")
        val offenders = sourceFiles().flatMap { file ->
            val text = file.readText()
            // An alias of MtsOutlinedTextField already moves the focus with Tab.
            val aliased = Regex("""MtsOutlinedTextField as (\w+)""").findAll(text).map { it.groupValues[1] }.toSet()
            call.findAll(text).mapNotNull { match ->
                if (match.groupValues[1] in aliased) return@mapNotNull null
                if (text.substring(maxOf(0, match.range.first - 12), match.range.first).contains("fun ")) return@mapNotNull null
                val arguments = text.argumentsFrom(match.range.last)
                val fine = "singleLine = true" in arguments || "readOnly = true" in arguments || "tabMovesFocus" in arguments
                if (fine) null else "${file.path}:${text.take(match.range.first).count { it == '\n' } + 1}"
            }.toList()
        }
        assertEquals(emptyList(), offenders, "Give these fields singleLine = true or Modifier.tabMovesFocus().")
    }

    /** The text between the parenthesis at [open] and the one that closes it. */
    private fun String.argumentsFrom(open: Int): String {
        var depth = 1
        var index = open + 1
        while (depth > 0 && index < length) {
            when (this[index]) {
                '(' -> depth++
                ')' -> depth--
            }
            index++
        }
        return substring(open, index)
    }
}
