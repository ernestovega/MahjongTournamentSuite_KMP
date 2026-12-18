package com.etologic.mahjongtournamentsuite.presentation.components

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Explanatory texts live in the tooltip of an info icon, never as text on the screen (Ernesto, 14-dic-2026: "todos esos
 * textos explicativos añaden mucho ruido, deberían estar en tooltips con un icono de info").
 *
 * Use [InfoTip] beside a control, [TextWithInfo] after a title or a label, the `info` of `MtsOutlinedTextField`,
 * `SelectField`, `DateField`, `FieldTitle`, `RegistrationFieldTitle`, `StatCard` and `TournamentFormSection`, and
 * [MtsDialogTitleWithInfo] for the explanation of a dialog. Errors, warnings and states stay in sight.
 *
 * The test finds a `Text`, `MtsDialogText` or a `supportingText` that shows a string whose name says it explains
 * (`_help`, `_info`, `_hint`, `_explanation`, `_note`, `_description`, `_intro`), and the old help composables.
 */
class ExplanatoryTextConventionTest {
    private val explanatory = Regex("""Res\.string\.(\w*?(?:_help|_info|_hint|_explanation|_note|_description|_intro)(?:_\w+)?)\b""")
    private val visibleText = Regex("""(?<![\w.])(Text|MtsDialogText|supportingText\s*=\s*\{\s*Text)\(""")
    private val oldHelpers = Regex("""fun (HelpText|FormHelp|FormHelpText|CardHelp)\(""")

    /**
     * Texts that stay in sight on purpose: what a confirmation will do, a warning, a state while something runs, and the
     * big text of a projection.
     */
    private val allowed = setOf(
        // The consequences of a change, in its confirmation.
        "pc_note",
        "pc_note_during",
        "delete_tournament_editors_note",
        // A warning in its own color.
        "preg_shared_email_note",
        // The state of an export that runs.
        "background_export_running_hint",
        // The big text of the projected QR, for the room.
        "table_qr_hint",
        // What to do, not an explanation: the call to the staff under a table and the line on top of the support form.
        "table_mistake_hint",
        "support_intro",
        // The dialog of the draw is the explanation itself, opened by its own button.
        "draw_help_intro",
        "draw_backup_intro",
        "draw_blocks_intro",
        // The commitment of the organizers is the dialog itself: they read it before they accept it.
        "reg_food_terms_intro",
    )

    private val files: List<File> by lazy {
        listOf("ui", "adminApp", "playerApp", "suite")
            .map { File("../$it/src") }
            .filter { it.exists() }
            .flatMap { root ->
                root.walkTopDown()
                    .filter { it.isFile && it.extension == "kt" }
                    .filterNot { file -> file.path.split(File.separatorChar).any { it.endsWith("Test") || it == "test" } }
                    .toList()
            }
    }

    @Test
    fun explanatoryTextsAreInTooltips() {
        val offenders = files.flatMap { file ->
            val source = file.readText()
            visibleText.findAll(source).mapNotNull { call ->
                // The first argument of the text: up to the end of its line, or the next line when it starts there.
                val start = call.range.last + 1
                val lineEnd = source.indexOf('\n', start).let { if (it < 0) source.length else it }
                val firstLine = source.substring(start, lineEnd)
                val argument = if (firstLine.isBlank()) {
                    val next = source.indexOf('\n', lineEnd + 1).let { if (it < 0) source.length else it }
                    source.substring(lineEnd, next)
                } else {
                    firstLine
                }
                explanatory.findAll(argument).map { it.groupValues[1] }.firstOrNull { it !in allowed }?.let { key ->
                    "${file.name}:${source.substring(0, call.range.first).count { it == '\n' } + 1} shows $key as text"
                }
            }.toList()
        }
        assertEquals(emptyList(), offenders, "Explanatory texts go in the tooltip of an info icon (InfoTip / TextWithInfo / info =)")
    }

    @Test
    fun noHelpTextComposables() {
        val offenders = files.filter { oldHelpers.containsMatchIn(it.readText()) }.map { it.name }
        assertEquals(emptyList(), offenders, "Help texts on the screen are gone: use InfoTip or TextWithInfo")
    }
}
