package com.etologic.mahjongtournamentsuite.presentation.components

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * In a dialog whose content scrolls, with more than one button, the buttons go at the end of the content, inside its
 * scroll (Ernesto, 29-nov-2026): [MtsDialogScrollButtons], and `confirmButton = ButtonsInContent`. The scan reads
 * every `AlertDialog(` call of the sources: a scroll in its text slot and two or more buttons in its confirm or
 * dismiss slot break the rule, and so do buttons in the scroll with another confirm slot.
 *
 * The buttons of every dialog also go one under the other and centered (Ernesto, 1-dec-2026): the dismiss slot of
 * Material puts its button on the same line as the confirm one, so it stays empty, and two or more buttons in the
 * confirm slot go in [MtsDialogButtons] (or a centered column). A calendar goes in [MtsDatePickerDialog].
 */
class DialogScrollButtonsConventionTest {
    private val scroll = Regex("""inDialog = true|dialogVerticalScroll\(|verticalScroll\(|LazyColumn\(|ScrollableColumnWithScrollbar\(|LazyColumnWithScrollbar\(""")
    private val button = Regex("""(?<![\w.])(?!Icon|Radio|Segmented)\w*Button\(""")
    private val dialog = Regex("""(?<![\w.])AlertDialog\(""")
    private val anyDialog = Regex("""(?<![\w.])(AlertDialog|DatePickerDialog|BasicAlertDialog)\(""")

    private fun sourceFiles(): List<File> = listOf("designsystem", "ui", "adminApp", "playerApp", "suite")
        .map { File("../$it/src") }
        .filter { it.exists() }
        .flatMap { root ->
            root.walkTopDown()
                .filter { it.isFile && it.extension == "kt" && it.name != "DialogBack.kt" }
                .filterNot { file -> file.path.split(File.separatorChar).any { it.endsWith("Test") || it == "test" } }
                .toList()
        }

    /** The index of the bracket that closes the one at [start], skipping strings and comments. */
    private fun closing(source: String, start: Int, open: Char, close: Char): Int {
        var depth = 0
        var i = start
        while (i < source.length) {
            when {
                source.startsWith("\"\"\"", i) -> {
                    i = source.indexOf("\"\"\"", i + 3) + 3
                    continue
                }
                source[i] == '"' -> {
                    var j = i + 1
                    while (j < source.length && source[j] != '"') {
                        if (source[j] == '\\') j++
                        j++
                    }
                    i = j + 1
                    continue
                }
                source.startsWith("//", i) -> {
                    i = source.indexOf('\n', i).let { if (it < 0) source.length else it }
                    continue
                }
                source.startsWith("/*", i) -> {
                    i = source.indexOf("*/", i) + 2
                    continue
                }
                source[i] == open -> depth++
                source[i] == close -> {
                    depth--
                    if (depth == 0) return i
                }
            }
            i++
        }
        return source.length - 1
    }

    /** The lambda of the slot [name] of the call that spans [range], or an empty text. */
    private fun slot(source: String, range: IntRange, name: String): String {
        val at = source.indexOf("$name = {", range.first).takeIf { it in range } ?: return ""
        val start = at + name.length + 3
        return source.substring(start, closing(source, start, '{', '}') + 1)
    }

    private fun offenders(file: File): List<String> {
        val source = file.readText()
        return dialog.findAll(source).mapNotNull { match ->
            val before = source.substring(maxOf(0, match.range.first - 4), match.range.first)
            if (before.endsWith("fun ")) return@mapNotNull null
            val call = match.range.last..closing(source, match.range.last, '(', ')')
            val scrolls = scroll.containsMatchIn(slot(source, call, "text"))
            val fixed = button.findAll(slot(source, call, "confirmButton") + slot(source, call, "dismissButton")).count()
            val inScroll = slot(source, call, "text").contains("MtsDialogScrollButtons")
            val buttonsInContent = source.substring(call.first, call.last).contains("confirmButton = ButtonsInContent")
            val line = source.substring(0, match.range.first).count { it == '\n' } + 1
            if ((scrolls && fixed > 1) || (inScroll && !buttonsInContent)) "${file.path}:$line" else null
        }.toList()
    }

    private fun rowOffenders(file: File): List<String> {
        val source = file.readText()
        return anyDialog.findAll(source).mapNotNull { match ->
            val before = source.substring(maxOf(0, match.range.first - 4), match.range.first)
            if (before.endsWith("fun ")) return@mapNotNull null
            val call = match.range.last..closing(source, match.range.last, '(', ')')
            val dismiss = slot(source, call, "dismissButton")
            val confirm = slot(source, call, "confirmButton")
            val stacked = confirm.contains("MtsDialogButtons") || confirm.contains("MtsDialogScrollButtons") || confirm.contains("Column(")
            val line = source.substring(0, match.range.first).count { it == '\n' } + 1
            // The DatePickerDialog of Material keeps only one line for its buttons: MtsDatePickerDialog stacks them.
            val rawDatePicker = match.value.startsWith("DatePickerDialog")
            if (rawDatePicker || dismiss.isNotEmpty() || (button.findAll(confirm).count() > 1 && !stacked)) "${file.path}:$line" else null
        }.toList()
    }

    @Test
    fun theButtonsOfADialogGoOneUnderTheOther() {
        assertEquals(
            emptyList(),
            sourceFiles().flatMap(::rowOffenders),
            "Put the buttons of a dialog in MtsDialogButtons, in its confirm slot, and leave the dismiss slot empty. A calendar goes in MtsDatePickerDialog.",
        )
    }

    @Test
    fun theScanFindsTheDialogs() {
        val dialogs = sourceFiles().sumOf { dialog.findAll(it.readText()).count() }
        assert(dialogs > 50) { "Only $dialogs dialogs. The working directory is ${File(".").absolutePath}." }
    }

    @Test
    fun theButtonsOfAScrollingDialogScrollWithItsContent() {
        assertEquals(
            emptyList(),
            sourceFiles().flatMap(::offenders),
            "Put the buttons of a dialog that scrolls at the end of its content, in MtsDialogScrollButtons, with confirmButton = ButtonsInContent.",
        )
    }
}
