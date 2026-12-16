package com.etologic.mahjongtournamentsuite.presentation.components

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Every icon, flag, wind or trophy beside a text grows with the letters only up to 150 % (Ernesto, 16-dic-2026: the
 * trophies of the places at 200 % were "demasiado grandes"). Its size goes through `withTextScale()` (or
 * `photoWithTextScale()` for a photo), which stop at `MtsMaxGrowthScale`.
 *
 * Out of the rule, so they are caught here:
 * - a size taken from the letters (`fontSize.toDp()`, `lineHeight.toDp()`, `.sp.toDp()`) or multiplied by the `fontScale`
 *   of the user, which grows as much as the letters;
 * - `roomForText()`, the room of a text that grows as much as the letters, used for the size of an icon.
 *
 * The projected screens (Timer, projected ranking and QR) take their sizes from the size of the room's screen, not from
 * the letters of the user.
 */
class IconGrowthConventionTest {
    /** A call that gives the size of an icon or a picture. */
    private val iconSize = Regex("""(\.size\(|\bsize\s*=|\biconSize\s*=|\bwidth\s*=\s*[\w.()]+\.dp|Icon\()""")

    /** A size that grows as much as the letters. */
    private val unbounded = Regex("""(fontSize\.toDp\(\)|lineHeight\.toDp\(\)|\.sp\.toDp\(\)|fontScale\b|roomForText\(\))""")

    /** Files whose sizes do not follow the letters of the user, or that define the sizes. */
    private val skipped = setOf("TimerScreen.kt", "TimerScreenParts.kt", "RankingProjectionLayout.kt", "RankingProjectionLayoutParts.kt", "TableQrScreen.kt", "MtsCatalog.kt", "MtsTextScale.kt", "TextSize.kt")

    private val files: List<File> by lazy {
        listOf("designsystem", "ui", "adminApp", "playerApp", "suite")
            .map { File("../$it/src") }
            .filter { it.exists() }
            .flatMap { root ->
                root.walkTopDown()
                    .filter { it.isFile && it.extension == "kt" && it.name !in skipped }
                    .filterNot { file -> file.path.split(File.separatorChar).any { it.endsWith("Test") || it == "test" || it == "e2eSupport" } }
                    .toList()
            }
    }

    @Test
    fun iconsGrowOnlyUpToTheCommonTop() {
        val offenders = files.flatMap { file ->
            val lines = file.readLines()
            lines.indices.filter { i ->
                val line = lines[i]
                val trimmed = line.trimStart()
                val comment = trimmed.startsWith("//") || trimmed.startsWith("*")
                !comment && iconSize.containsMatchIn(line) && unbounded.containsMatchIn(line)
            }.map { "${file.name}:${it + 1}: ${lines[it].trim()}" }
        }
        assertEquals(emptyList(), offenders, "An icon beside a text grows only up to 150 %: give its size with withTextScale()")
    }

    @Test
    fun theSizesOfTheIconsGoThroughTheCommonTop() {
        // The rule finds what it must: these lines grow an icon as much as the letters.
        val bad = listOf(
            "Icon(icon, null, Modifier.size(with(density) { style.fontSize.toDp() }))",
            "Icon(icon, null, Modifier.size(18.dp.roomForText()))",
            "Box(Modifier.size(12.dp * LocalDensity.current.fontScale))",
        )
        bad.forEach { assertEquals(true, iconSize.containsMatchIn(it) && unbounded.containsMatchIn(it), it) }
        val good = "Icon(icon, null, Modifier.size(18.dp.withTextScale()))"
        assertEquals(false, iconSize.containsMatchIn(good) && unbounded.containsMatchIn(good))
    }
}
