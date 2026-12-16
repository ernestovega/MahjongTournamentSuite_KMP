package com.etologic.mahjongtournamentsuite.presentation.components

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Every text bigger than a quarter above the body text grows with the letters only up to that size (Ernesto,
 * 15-dic-2026: "88 points" in the Combination dialog was still bigger than the dialog title at 200 %).
 *
 * A style of the big Material sizes (`titleLarge`, `headline…`, `display…`) or a size of more than 17.5 sp written by
 * hand goes through `holdingTitle()` (titles, names, numbers) or `holdingBigText()` (big numbers that keep their
 * size), in the same expression. A `when` that picks the size checks the line that closes it; a `val` that keeps the
 * style checks the lines that use it.
 *
 * Out of the rule: the projected screens (Timer, projected ranking and QR), whose sizes come from the size of the room's
 * screen and not from the letters of the user, and the name of the suite on the sign in, a brand with its own size.
 */
class TitleGrowthConventionTest {
    private val bigStyle = Regex("""typography\.(titleLarge|headline\w+|display\w+)\b(?!\.font)""")
    private val bigSize = Regex("""fontSize\s*=\s*(\d+(?:\.\d+)?)\.sp""")
    private val holding = Regex("""holding(Title|BigText)\(""")
    private val keptStyle = Regex("""\bval\s+(\w+)\s*=""")

    /** Files whose texts do not follow the letters of the user. */
    private val projectedScreens = setOf("TimerScreen.kt", "TimerScreenParts.kt", "RankingProjectionLayout.kt", "RankingProjectionLayoutParts.kt", "TableQrScreen.kt", "MtsCatalog.kt")

    /** Single lines out of the rule, by file and a piece of the line. */
    private val allowed = listOf(
        // The name of the suite: a brand, made smaller on its own with big letters (SignInForm).
        "MtsTextStyles.kt" to "TitleFontFamily(\"en\")",
    )

    private val files: List<File> by lazy {
        listOf("designsystem", "ui", "adminApp", "playerApp", "suite")
            .map { File("../$it/src") }
            .filter { it.exists() }
            .flatMap { root ->
                root.walkTopDown()
                    .filter { it.isFile && it.extension == "kt" && it.name !in projectedScreens }
                    .filterNot { file -> file.path.split(File.separatorChar).any { it.endsWith("Test") || it == "test" || it == "e2eSupport" } }
                    .toList()
            }
    }

    private fun isBig(line: String): Boolean = bigStyle.containsMatchIn(line) || bigSize.findAll(line).any { it.groupValues[1].toFloat() > MAX_PLAIN_SP }

    /** True when the expression of [index] in [lines] holds its size. */
    private fun holds(lines: List<String>, index: Int): Boolean {
        val line = lines[index]
        if (holding.containsMatchIn(line)) return true
        val indent = line.indexOfFirst { !it.isWhitespace() }
        val after = lines.drop(index + 1).take(LOOK_AHEAD)
        // A branch of a `when`, or an argument of a call that goes on: up to the line that closes it.
        val closing = after.indexOfFirst { next ->
            val trimmed = next.trimStart()
            (trimmed.startsWith("}") || trimmed.startsWith(")")) && next.indexOfFirst { !it.isWhitespace() } < indent
        }
        if (closing >= 0 && after.take(closing + 1).any { holding.containsMatchIn(it) }) return true
        // A style kept in a value: the lines that use it hold it.
        val kept = keptStyle.find(line)?.groupValues?.get(1)
        return kept != null && after.any { Regex("""\b$kept\.holding(Title|BigText)\(""").containsMatchIn(it) }
    }

    @Test
    fun bigTextsGrowOnlyALittle() {
        val offenders = files.flatMap { file ->
            val lines = file.readLines()
            lines.indices.filter { i ->
                val line = lines[i]
                val comment = line.trimStart().startsWith("//") || line.trimStart().startsWith("*")
                val isAllowed = allowed.any { (name, piece) -> file.name == name && piece in line }
                !comment && !isAllowed && isBig(line) && !holds(lines, i)
            }.map { "${file.name}:${it + 1}: ${lines[it].trim()}" }
        }
        assertEquals(emptyList(), offenders, "A big text grows with the letters only a little: add holdingTitle() (or holdingBigText() for a big number)")
    }

    private companion object {
        /** A quarter above the body text (14 sp): a bigger size must hold. */
        const val MAX_PLAIN_SP = 17.5f
        const val LOOK_AHEAD = 12
    }
}
