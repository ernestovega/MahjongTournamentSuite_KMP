package com.etologic.mahjongtournamentsuite.presentation.components

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The screens build their cards, notices and texts from the design system, never with their own copy of a card or a
 * text style (Ernesto, 2026-12-05). Before this test the apps had 36 Material cards and some 25 boxes drawn by hand,
 * each a little different (color, shadow, corners, border), and 285 texts with a weight or a size of their own in 99
 * combinations. A change of the look of the cards had to be made in some 50 places, and some were always missed.
 *
 * - A card is an [MtsCard] with an [MtsCardStyle]; a notice, banner or warning box is an [MtsNotice]. No Material
 *   `Card`, `OutlinedCard` or `ElevatedCard`, and no `Surface` with the corners of a card (`shapes.medium`, `large`,
 *   `extraLarge`) outside the design system.
 * - A text that stands out uses `style = ....emphasized()` (or `emphasizedIf`), never its own `fontWeight`. Inside an
 *   annotated text or a text drawn on a canvas, `fontWeight = MtsEmphasizedWeight`.
 * - A text size comes from the type scale (`MaterialTheme.typography`, `MtsTheme.typography`), never a literal `12.sp`.
 *
 * [allowed] holds the few files with a reason of their own, each with the reason. [pending] holds the files that are
 * being changed now by other work and move to the design system right after; it only shrinks.
 */
class DesignSystemConventionTest {
    private val allowed = mapOf(
        // Projected on a screen of the room or drawn into a shared image: their texts scale with the window or the image.
        "TimerScreen.kt" to "projection",
        "RankingProjectionLayout.kt" to "projection",
        "RankingStandaloneScreen.kt" to "projection",
        "TableQrScreen.kt" to "projection",
        "ResultsSummary.kt" to "shared image",
        "RankingShare.kt" to "shared image",
        // Charts and diagrams drawn on a canvas: their labels are sized to the drawing.
        "RoundCharts.kt" to "chart",
        "DrawFlowDiagram.kt" to "diagram",
        "StatisticsCharts.kt" to "chart",
        // The download links of the web: buttons drawn as cards, with the shape of a button.
        "AppDownloads.kt" to "button",
        // The top bar: its title shrinks to fit (AppScaffold) and the tiny medal digits.
        "AppScaffold.kt" to "fitted title",
        "LevelMedal.kt" to "medal digits",
        // A pop-up toast at the bottom of the window, and the round bubble of the pull to refresh.
        "BackgroundExports.kt" to "toast",
        "PullToRefresh.kt" to "indicator",
    )

    /** Files that other work is changing now (5-dic-2026, the Player app for older players). They move next. */
    private val pending = setOf(
        "HandEntryPanel.kt", "TableScreen.kt", "TournamentScreen.kt", "TournamentsScreen.kt", "RankingTab.kt",
        "PlayersTab.kt", "TeamsTab.kt", "TournamentInfoTab.kt", "HandDetails.kt", "WordFitText.kt", "TableSeats.kt",
        "SignInForm.kt", "StatisticsCards.kt", "StatisticsViews.kt",
        // Player files with the same patterns, done together with the ones above.
        "Registrations.kt", "RegisterDialog.kt", "ManageRegistrationDialog.kt", "NoEmaRegisterDialog.kt",
        "PenaltiesScreen.kt", "CombinationsScreen.kt", "TeamStatistics.kt",
    )

    private val designSystem = File("../designsystem/src")

    private fun sourceFiles(): List<File> = listOf("ui", "adminApp", "playerApp", "suite", "androidApp")
        .map { File("../$it/src") }
        .filter { it.exists() }
        .flatMap { root ->
            root.walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .filterNot { file -> file.path.split(File.separatorChar).any { it.endsWith("Test") || it == "test" } }
                .toList()
        }

    private val materialCard = Regex("""(?<![\w.])(Card|OutlinedCard|ElevatedCard)\(""")
    private val surfaceCall = Regex("""(?<![\w.])Surface\(""")
    private val cardShape = Regex("""shapes\.(medium|large|extraLarge)\b""")
    private val ownWeight = Regex("""(?<![\w.])fontWeight\s*=(?!\s*(MtsEmphasizedWeight\b|if \([^)]*\) MtsEmphasizedWeight\b|fontWeight\b|null\b|FontWeight\.Normal\b))""")
    private val literalSize = Regex("""(?<![\w.])\d+(\.\d+)?\.sp\b""")

    /** The arguments of the call that opens at [open] (the index of its bracket), skipping strings. */
    private fun arguments(source: String, open: Int): String {
        var depth = 0
        var i = open
        while (i < source.length) {
            when (source[i]) {
                '"' -> {
                    i++
                    while (i < source.length && source[i] != '"') {
                        if (source[i] == '\\') i++
                        i++
                    }
                }
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0) return source.substring(open + 1, i)
                }
            }
            i++
        }
        return source.substring(open + 1)
    }

    private fun lineOf(source: String, index: Int) = source.substring(0, index).count { it == '\n' } + 1

    private fun offenders(file: File): List<String> {
        val source = file.readText()
            // Comments and imports say nothing about the code.
            .replace(Regex("""//[^\n]*"""), "")
            .replace(Regex("""(?m)^import .*$"""), "")
        val found = mutableListOf<String>()
        materialCard.findAll(source).forEach { match ->
            if (!source.substring(maxOf(0, match.range.first - 4), match.range.first).endsWith("fun ")) {
                found += "${file.path}:${lineOf(source, match.range.first)}: Material ${match.groupValues[1]}, use MtsCard"
            }
        }
        surfaceCall.findAll(source).forEach { match ->
            if (cardShape.containsMatchIn(arguments(source, match.range.last))) {
                found += "${file.path}:${lineOf(source, match.range.first)}: Surface with the corners of a card, use MtsCard or MtsNotice"
            }
        }
        ownWeight.findAll(source).forEach { match ->
            found += "${file.path}:${lineOf(source, match.range.first)}: own fontWeight, use style = ....emphasized()"
        }
        literalSize.findAll(source).forEach { match ->
            found += "${file.path}:${lineOf(source, match.range.first)}: literal text size ${match.value}, use the type scale"
        }
        return found
    }

    @Test
    fun theScanFindsTheSources() {
        assert(sourceFiles().size > 200) { "The scan found ${sourceFiles().size} files. The working directory is ${File(".").absolutePath}." }
        assert(File(designSystem, "commonMain/kotlin/com/etologic/mahjongtournamentsuite/presentation/components/MtsCard.kt").exists())
    }

    @Test
    fun screensUseTheCardsNoticesAndTextStylesOfTheDesignSystem() {
        val offenders = sourceFiles().filterNot { it.name in allowed || it.name in pending }.flatMap(::offenders)
        assertEquals(
            emptyList(),
            offenders,
            "Use MtsCard / MtsNotice and the type scale with .emphasized() (docs/design-system.md, \"One card, one notice, one bold\").",
        )
    }

    @Test
    fun theListsOfExceptionsStayShort() {
        val names = sourceFiles().map { it.name }.toSet()
        // A file that left the code, or that no longer breaks the rule, leaves the list.
        val stale = (allowed.keys + pending).filter { name ->
            name !in names || sourceFiles().filter { it.name == name }.all { offenders(it).isEmpty() }
        }
        assertEquals(emptyList(), stale, "Take these files out of the allowed or pending list of DesignSystemConventionTest.")
    }
}
