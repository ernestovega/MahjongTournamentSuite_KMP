package com.etologic.mahjongtournamentsuite.presentation.components

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Dialogs have no Close button: a cross in the top right corner closes them ([ClosableDialogTitle]), and the content
 * takes that height (Ernesto, 15-dic-2026). An OK, a Done or a Cancel that only closes goes too. The scan reads every
 * source of the apps and fails on a button whose text is a string that says "Close", "OK", "Done", "Cancel",
 * "Later", "Not now" or "Dismiss" in English, or the word itself (Later, 17-dic-2026).
 */
class DialogCloseButtonConventionTest {
    private val modules = listOf("designsystem", "ui", "adminApp", "playerApp", "suite")

    /** Screens, inline editors and pickers, not dialogs, with a button of their own. */
    private val allowed = mapOf(
        "PlayerCountChoose.kt" to "a whole screen (the player count): its Cancel goes back",
        "PlayerCountReview.kt" to "a whole screen (the player count): its result and its lock end with Close",
        "DateField.kt" to "a calendar: OK confirms the date that was picked and Cancel keeps the old one",
        "TournamentFormFields.kt" to "the date, time and colour pickers: OK confirms what was picked and Cancel keeps the old one",
        "HandEntryPanel.kt" to "the hand entry is a panel of the table, not a dialog: Cancel leaves it",
        "ChosenStatisticsBar.kt" to "a bar of the screen: Cancel leaves the choice of statistics",
        "RegistrationSettingsPanel.kt" to "an inline editor of a setting with its Cancel and Save",
    )

    /** A Cancel that drops the player that was picked, inside the dialog, which stays open. */
    private val unpicks = listOf("registration-unpick", "registration-ema-number-change")

    private fun closeStrings(): Set<String> = modules
        .map { File("../$it/src/commonMain/composeResources/values") }
        .filter { it.exists() }
        .flatMap { dir -> dir.listFiles().orEmpty().filter { it.extension == "xml" } }
        .flatMap { file -> Regex("""<string name="(\w+)">(?:Close|OK|Done|Cancel|Later|Not now|Dismiss)</string>""").findAll(file.readText()).map { it.groupValues[1] }.toList() }
        .toSet()

    private fun sourceFiles(): List<File> = modules
        .map { File("../$it/src") }
        .filter { it.exists() }
        .flatMap { root ->
            root.walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .filterNot { file -> file.path.split(File.separatorChar).any { it.endsWith("Test") || it == "test" } }
                .toList()
        }

    @Test
    fun dialogsCloseWithTheCrossOfTheirTitle() {
        val names = closeStrings()
        check(names.isNotEmpty()) { "No string says Close: the scan reads the wrong folders" }
        val button = Regex("""ButtonText\(\s*(?:stringResource\([^)]*Res\.string\.(\w+)\b|"(?:Close|OK|Done|Cancel|Later|Not now|Dismiss)")""")
        val offenders = sourceFiles()
            .filter { it.name !in allowed }
            .flatMap { file ->
                button.findAll(file.readText())
                    .filter { match -> match.groupValues[1].isEmpty() || match.groupValues[1] in names }
                    .filterNot { match -> unpicks.any { it in file.readText().substring(maxOf(0, match.range.first - 300), match.range.first) } }
                    .map { "${file.name}: ${it.value}" }
                    .toList()
            }
        assertEquals(emptyList(), offenders, "Close, OK, Done or Cancel buttons that only close: use ClosableDialogTitle and no button")
    }
}
