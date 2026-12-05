package com.etologic.mahjongtournamentsuite.presentation.components

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Every screen and every dialog scrolls (Ernesto, 2026-12-05): with large letters, a small phone or both, nothing is
 * cut and no button is squeezed. It costs nothing and no design has to assume that its content always fits.
 *
 * - Dialogs: the `AlertDialog` of `ui` puts its text in a vertical scroll by itself. A dialog whose text already scrolls
 *   (a lazy list, its own `verticalScroll`, the buttons in the content) must say `textScrolls = true` or
 *   `confirmButton = ButtonsInContent`, because a scroll inside another one in the same direction cannot be measured.
 *   And it must say so only when it is true, or its text would not scroll.
 * - Screens: the content of every `ScreenColumn` scrolls (`scrollable = true`) or holds the list that scrolls.
 *
 * The scan follows the composables that a slot calls, three levels deep, to find their scroll.
 */
class DefensiveScrollConventionTest {
    private val scroll = Regex(
        """inDialog = true|dialogVerticalScroll\(|verticalScroll\(|verticalScrollWithIndicators\(|LazyColumn\(|LazyVerticalGrid\(|ScrollableColumnWithScrollbar\(|LazyColumnWithScrollbar\(|DialogListCard\(|PlayerLinesCard\(""",
    )
    private val call = Regex("""(?<![\w.])([A-Z]\w*)\(""")
    private val plain = setOf("Text", "Column", "Row", "Box", "Icon", "Spacer", "Modifier", "ButtonText")

    private val files: List<File> by lazy {
        listOf("designsystem", "ui", "adminApp", "playerApp", "suite")
            .map { File("../$it/src") }
            .filter { it.exists() }
            .flatMap { root ->
                root.walkTopDown()
                    .filter { it.isFile && it.extension == "kt" && it.name != "DialogBack.kt" }
                    .filterNot { file -> file.path.split(File.separatorChar).any { it.endsWith("Test") || it == "test" } }
                    .toList()
            }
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

    /** The bodies of the composables of the sources, by name. */
    private val bodies: Map<String, List<String>> by lazy {
        val found = mutableMapOf<String, MutableList<String>>()
        files.forEach { file ->
            val source = file.readText()
            Regex("""fun (?:[\w.<>]+\.)?([A-Z]\w*)\(""").findAll(source).forEach { match ->
                val argsEnd = closing(source, match.range.last, '(', ')')
                val open = source.indexOf('{', argsEnd)
                if (open < 0 || open - argsEnd > 200) return@forEach
                found.getOrPut(match.groupValues[1]) { mutableListOf() } += source.substring(open, closing(source, open, '{', '}') + 1)
            }
        }
        found
    }

    private fun scrolls(text: String, depth: Int = 0): Boolean {
        if (scroll.containsMatchIn(text)) return true
        if (depth > 3) return false
        return call.findAll(text).map { it.groupValues[1] }.distinct().filter { it !in plain }
            .any { name -> bodies[name].orEmpty().any { scrolls(it, depth + 1) } }
    }

    private fun lineOf(source: String, index: Int) = source.substring(0, index).count { it == '\n' } + 1

    @Test
    fun theScanFindsTheDialogsAndScreens() {
        val dialogs = files.sumOf { Regex("""(?<![\w.])AlertDialog\(""").findAll(it.readText()).count() }
        assert(dialogs > 50) { "Only $dialogs dialogs. The working directory is ${File(".").absolutePath}." }
    }

    @Test
    fun everyDialogScrollsOnceAndOnlyOnce() {
        val offenders = files.flatMap { file ->
            val source = file.readText()
            Regex("""(?<![\w.])AlertDialog\(""").findAll(source).mapNotNull { match ->
                if (source.substring(maxOf(0, match.range.first - 4), match.range.first).endsWith("fun ")) return@mapNotNull null
                val dialog = source.substring(match.range.first, closing(source, match.range.last, '(', ')') + 1)
                val at = dialog.indexOf("text = {").takeIf { it >= 0 } ?: return@mapNotNull null
                val text = dialog.substring(at + 7, closing(dialog, at + 7, '{', '}') + 1)
                val ownScroll = dialog.contains("ButtonsInContent") || dialog.contains("textScrolls = true")
                when {
                    scrolls(text) && !ownScroll -> "${file.path}:${lineOf(source, match.range.first)}: its text scrolls, add textScrolls = true"
                    !scrolls(text) && dialog.contains("textScrolls = true") -> "${file.path}:${lineOf(source, match.range.first)}: its text does not scroll, remove textScrolls"
                    else -> null
                }
            }.toList()
        }
        assertEquals(emptyList(), offenders, "Each dialog scrolls once: by itself (the default) or by its own scroll with textScrolls = true.")
    }

    @Test
    fun everyScreenColumnScrolls() {
        val offenders = files.flatMap { file ->
            val source = file.readText()
            Regex("""(?<![\w.])ScreenColumn\(""").findAll(source).mapNotNull { match ->
                if (source.substring(maxOf(0, match.range.first - 4), match.range.first).endsWith("fun ")) return@mapNotNull null
                val argsEnd = closing(source, match.range.last, '(', ')')
                var body = source.substring(match.range.first, argsEnd + 1)
                if (source.substring(argsEnd + 1).trimStart().startsWith("{")) {
                    val open = source.indexOf('{', argsEnd)
                    body += source.substring(open, closing(source, open, '{', '}') + 1)
                }
                if (body.contains("scrollable = true") || scrolls(body)) null else "${file.path}:${lineOf(source, match.range.first)}"
            }.toList()
        }
        assertEquals(emptyList(), offenders, "Give the ScreenColumn scrollable = true, or a list that scrolls, so large letters never cut it.")
    }
}
