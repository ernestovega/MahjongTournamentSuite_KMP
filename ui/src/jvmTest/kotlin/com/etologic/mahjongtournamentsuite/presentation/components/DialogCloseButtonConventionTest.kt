package com.etologic.mahjongtournamentsuite.presentation.components

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Dialogs have no Close button: a cross in the top right corner closes them ([ClosableDialogTitle]), and the content
 * takes that height (Ernesto, 15-dic-2026). An OK or a Done that only closes goes too. Buttons for a real choice, like
 * Cancel, stay. The scan reads every source of the apps and fails on a button whose text is a string that says
 * "Close", "OK" or "Done" in English, or the word itself.
 */
class DialogCloseButtonConventionTest {
    private val modules = listOf("designsystem", "ui", "adminApp", "playerApp", "suite")

    /** Screens, not dialogs, that end with a Close button of their own. */
    private val allowed = mapOf(
        "PlayerCountScreen.kt" to "a whole screen: its result and its lock end with Close, which goes back",
        "DateField.kt" to "the OK of a calendar confirms the date that was picked",
        "TournamentFormFields.kt" to "the OK of the date, time and colour pickers confirms what was picked",
    )

    private fun closeStrings(): Set<String> = modules
        .map { File("../$it/src/commonMain/composeResources/values") }
        .filter { it.exists() }
        .flatMap { dir -> dir.listFiles().orEmpty().filter { it.extension == "xml" } }
        .flatMap { file -> Regex("""<string name="(\w+)">(?:Close|OK|Done)</string>""").findAll(file.readText()).map { it.groupValues[1] }.toList() }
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
        val button = Regex("""ButtonText\(\s*(?:stringResource\([^)]*Res\.string\.(\w+)\b|"(?:Close|OK|Done)")""")
        val offenders = sourceFiles()
            .filter { it.name !in allowed }
            .flatMap { file ->
                button.findAll(file.readText())
                    .filter { match -> match.groupValues[1].isEmpty() || match.groupValues[1] in names }
                    .map { "${file.name}: ${it.value}" }
                    .toList()
            }
        assertEquals(emptyList(), offenders, "Close, OK or Done buttons that only close: use ClosableDialogTitle and no button")
    }
}
