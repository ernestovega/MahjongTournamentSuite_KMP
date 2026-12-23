package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtra
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraAnswer
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraOption
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraType
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtras
import com.etologic.mahjongtournamentsuite.domain.model.formatMoney
import com.etologic.mahjongtournamentsuite.domain.model.formatPriceChange
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsMaxGrowthScale
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasizedIf
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.util.formatLocalizedDate
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.extras_change_until
import mahjongtournamentsuite.ui.generated.resources.extras_fee
import mahjongtournamentsuite.ui.generated.resources.extras_locked
import mahjongtournamentsuite.ui.generated.resources.extras_no
import mahjongtournamentsuite.ui.generated.resources.extras_required
import mahjongtournamentsuite.ui.generated.resources.extras_total
import mahjongtournamentsuite.ui.generated.resources.extras_yes
import org.jetbrains.compose.resources.stringResource

/** The decimal separator of the language of the app: a point in English, a comma in the other languages. */
fun moneyDecimalSeparator(): Char = if (Locale.current.language == "en") '.' else ','

/** An amount in the currency of the tournament, as the people read it: "60 €", "£60". */
fun money(cents: Long, currency: String): String = formatMoney(cents, currency, moneyDecimalSeparator())

/** A price that adds or takes: "+35 €", "−15 €", or empty for zero. */
fun priceChange(cents: Long, currency: String): String = formatPriceChange(cents, currency, moneyDecimalSeparator())

/** The text of an option: its label, or yes and no for a YES_NO question. */
@Composable
fun extraOptionLabel(field: RegistrationExtra, optionId: String): String = when {
    field.type == RegistrationExtraType.YES_NO && optionId == RegistrationExtra.YES -> stringResource(Res.string.extras_yes)
    field.type == RegistrationExtraType.YES_NO && optionId == RegistrationExtra.NO -> stringResource(Res.string.extras_no)
    else -> field.option(optionId)?.label ?: optionId
}

/** The answer in a few words: "Yes", "Fish", "Sat, Sun", the text. Empty without an answer. */
@Composable
fun extraAnswerText(field: RegistrationExtra, answer: RegistrationExtraAnswer?): String {
    if (answer == null) return ""
    if (field.type == RegistrationExtraType.TEXT) return answer.text
    return answer.optionIds.map { extraOptionLabel(field, it) }.joinToString(", ")
}

/**
 * The title of a field of the registration, above the field: every field of the form has its title on top, also the
 * text fields, which then have no label inside (Ernesto, 29-nov).
 */
@Composable
fun RegistrationFieldTitle(text: String, modifier: Modifier = Modifier, info: String? = null) {
    // The explanation of the field goes in the tooltip of an info icon (Ernesto, 14-dic-2026).
    TextWithInfo(text, info, modifier, style = MaterialTheme.typography.titleSmall.emphasized(), textAlign = TextAlign.Start)
}

/**
 * The title of a field of a registration screen-form in the middle of its line, with its explanation in an info icon
 * (Ernesto, 23-dic-2026: titles in the separators instead of a line and a title above each field). In Gang of Three,
 * the font of the titles; a long title wraps in the middle and keeps some line on each side.
 */
@Composable
fun RegistrationTitledDivider(text: String, modifier: Modifier = Modifier, info: String? = null) {
    MtsTitledDivider(modifier.padding(vertical = MtsTheme.spacing.sm)) {
        TextWithInfo(
            text,
            info,
            style = MaterialTheme.typography.titleSmall.emphasized().copy(fontFamily = MaterialTheme.typography.titleMedium.fontFamily),
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * The extra options of the registration, as the person or an organizer answers them: yes or no, one option, several
 * options or a text, each option with what it adds to the fee. A question that depends on a "no" is hidden. The
 * questions of [lockedIds] show their answer without a change (the time to change it is over).
 */
@Composable
fun RegistrationExtrasForm(
    fields: List<RegistrationExtra>,
    answers: Map<String, RegistrationExtraAnswer>,
    onAnswers: (Map<String, RegistrationExtraAnswer>) -> Unit,
    currency: String,
    modifier: Modifier = Modifier,
    lockedIds: Set<String> = emptySet(),
    enabled: Boolean = true,
    showChangeUntil: Boolean = true,
    /**
     * Whether each question is headed by its title in the middle of a line, in place of a plain line between the
     * questions and the title above each one (Ernesto, 23-dic-2026, in the screen-forms of the registration).
     */
    titledDividers: Boolean = false,
    /**
     * The questions to show, of those visible. The screen-forms put the required ones in their first section and
     * the others in the fee (Ernesto, 23-dic-2026: the first section holds all and only the required data).
     */
    only: (RegistrationExtra) -> Boolean = { true },
) {
    // With titles in the lines, each title keeps the room of the gap itself, the same above and below.
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(if (titledDividers) 0.dp else MtsTheme.spacing.md)) {
        val visibleFields = RegistrationExtras.visible(fields, answers).filter(only)
        visibleFields.forEachIndexed { index, field ->
            // Each question apart from the one before, with a plain line: no diamond, which is for sections
            // (Ernesto, 14-dic-2026). The line keeps the same room above and below (always symmetric): a question that
            // ends in options ends in the empty band of their touch area, so the line takes that band below too; one
            // that ends in a text or a field ends at its letters, under the title line of the next one.
            if (index > 0 && !titledDividers) {
                val previous = visibleFields[index - 1]
                val endsInOptions = previous.type != RegistrationExtraType.TEXT &&
                    previous.id !in lockedIds &&
                    !(showChangeUntil && previous.changeUntil != null)
                MtsDivider(
                    Modifier.padding(
                        top = if (endsInOptions) 0.dp else MtsTheme.spacing.xxs,
                        bottom = if (endsInOptions) MtsTheme.spacing.sm + MtsTheme.spacing.xxs else 0.dp,
                    ),
                )
            }
            val locked = field.id in lockedIds
            val canChange = enabled && !locked
            val answer = answers[field.id] ?: RegistrationExtraAnswer()
            fun set(value: RegistrationExtraAnswer) = onAnswers(answers + (field.id to value))
            Column(Modifier.fillMaxWidth().testTag("extra-${field.id}")) {
                // Under a title in the middle of its line, the notes of the question are centred too.
                val notesAlign = if (titledDividers) TextAlign.Center else TextAlign.Start
                val notesModifier = if (titledDividers) Modifier.fillMaxWidth() else Modifier
                if (titledDividers) {
                    // The same empty room above and below the title (Ernesto, 14-dic-2026: always symmetric). Options
                    // bring the empty band of their touch area; a text field and a text bring nothing.
                    val spacing = MtsTheme.spacing
                    val optionsBand = spacing.sm + spacing.xxs
                    val gap = spacing.lg
                    val previous = visibleFields.getOrNull(index - 1)
                    val bandAbove = when {
                        previous == null -> gap
                        previous.id in lockedIds || (showChangeUntil && previous.changeUntil != null) -> 0.dp
                        previous.type == RegistrationExtraType.TEXT -> 0.dp
                        else -> optionsBand
                    }
                    val bandBelow = when {
                        field.description.isNotBlank() -> 0.dp
                        field.type == RegistrationExtraType.TEXT -> 0.dp
                        else -> optionsBand
                    }
                    // A long title wraps in the middle and the lines beside it get shorter, never gone.
                    RegistrationTitledDivider(field.title, Modifier.padding(top = gap - bandAbove, bottom = gap - bandBelow))
                } else {
                    RegistrationFieldTitle(field.title)
                }
                // In a screen-form the section says what is required: no mark on each question (Ernesto, 23-dic-2026).
                if (field.required && !titledDividers) {
                    Text(
                        stringResource(Res.string.extras_required),
                        notesModifier,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = notesAlign,
                    )
                }
                if (field.description.isNotBlank()) {
                    Text(
                        field.description,
                        notesModifier,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = notesAlign,
                    )
                }
                when (field.type) {
                    // Yes and No side by side: two short answers fit in one line (Ernesto, 29-nov). When a price would
                    // break into a second line in half the width, with big letters or a long word, they go one under the
                    // other (12-dic-2026), so the line under the question keeps the same room above and below.
                    RegistrationExtraType.YES_NO -> BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val texts = field.options.map { optionText(extraOptionLabel(field, it.id), priceChange(it.priceCents, currency)) }
                        val measurer = rememberTextMeasurer()
                        val style = MaterialTheme.typography.bodyMedium
                        val density = LocalDensity.current
                        val textRoom = (maxWidth - MtsTheme.spacing.sm) / 2 - RadioRoom * density.fontScale.coerceIn(1f, MtsMaxGrowthScale)
                        val sideBySide = density.fontScale < LARGE_TEXT_SCALE &&
                            texts.all { measurer.measure(it, style, softWrap = false, maxLines = 1).size.width <= with(density) { textRoom.toPx() } }
                        val optionRow: @Composable (RegistrationExtraOption, String, Modifier) -> Unit = { option, text, optionModifier ->
                            MtsRadioRow(
                                selected = option.id in answer.optionIds,
                                onClick = { set(RegistrationExtraAnswer(optionIds = listOf(option.id))) },
                                enabled = canChange,
                                modifier = optionModifier.testTag("extra-${field.id}-${option.id}"),
                            ) {
                                Text(text, style = style, modifier = Modifier.weight(1f))
                            }
                        }
                        if (sideBySide) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                                field.options.forEachIndexed { i, option -> optionRow(option, texts[i], Modifier.weight(1f)) }
                            }
                        } else {
                            Column(Modifier.fillMaxWidth()) {
                                field.options.forEachIndexed { i, option -> optionRow(option, texts[i], Modifier.fillMaxWidth()) }
                            }
                        }
                    }
                    RegistrationExtraType.ONE -> field.options.forEach { option ->
                        MtsRadioRow(
                            selected = option.id in answer.optionIds,
                            onClick = { set(RegistrationExtraAnswer(optionIds = listOf(option.id))) },
                            enabled = canChange,
                            modifier = Modifier.fillMaxWidth().testTag("extra-${field.id}-${option.id}"),
                        ) {
                            OptionText(extraOptionLabel(field, option.id), priceChange(option.priceCents, currency))
                        }
                    }
                    RegistrationExtraType.MANY -> field.options.forEach { option ->
                        MtsCheckboxRow(
                            checked = option.id in answer.optionIds,
                            onCheckedChange = { checked ->
                                val marked = if (checked) answer.optionIds + option.id else answer.optionIds - option.id
                                set(RegistrationExtraAnswer(optionIds = field.options.map { it.id }.filter { it in marked }))
                            },
                            enabled = canChange,
                            modifier = Modifier.fillMaxWidth().testTag("extra-${field.id}-${option.id}"),
                        ) {
                            OptionText(option.label, priceChange(option.priceCents, currency))
                        }
                    }
                    RegistrationExtraType.TEXT -> OutlinedTextField(
                        value = answer.text,
                        onValueChange = { set(RegistrationExtraAnswer(text = it.take(RegistrationExtra.MAX_TEXT_LENGTH))) },
                        enabled = canChange,
                        modifier = Modifier.fillMaxWidth().padding(top = MtsTheme.spacing.xs).testTag("extra-${field.id}-text").tabMovesFocus(),
                    )
                }
                val until = field.changeUntil
                when {
                    locked -> Text(stringResource(Res.string.extras_locked), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    showChangeUntil && until != null -> Text(
                        stringResource(Res.string.extras_change_until, formatLocalizedDate(until)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** The option with its price in brackets, as part of its label: "No (−15 €)" (Ernesto, 29-nov). */
@Composable
private fun androidx.compose.foundation.layout.RowScope.OptionText(label: String, price: String) {
    Text(optionText(label, price), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
}

/** The price never breaks inside: "(+35 €)" goes whole to the next line when it does not fit. */
private fun optionText(label: String, price: String): String = if (price.isEmpty()) label else "$label (${price.replace(' ', '\u00A0')})"

/** The width of a radio button with its touch area, beside the text of its option. */
private val RadioRoom = 48.dp

/**
 * What the person pays and why, as lines of label and value: the fee, each answered question with its price or its
 * answer, and the total. Nothing when the tournament has no fee and no answered question.
 */
@Composable
fun RegistrationExtrasSummary(
    feeCents: Long?,
    currency: String,
    fields: List<RegistrationExtra>,
    answers: Map<String, RegistrationExtraAnswer>,
    modifier: Modifier = Modifier,
) {
    val visible = RegistrationExtras.visible(fields, answers).filter { answers[it.id]?.isEmpty == false }
    val total = RegistrationExtras.totalCents(feeCents, fields, answers)
    if (feeCents == null && visible.isEmpty()) return
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
        if (feeCents != null) SummaryLine(stringResource(Res.string.extras_fee), money(feeCents, currency))
        // Each question with a divider over it, as the rows of the summary of the registrations (Ernesto, 29-nov): the
        // question small, the answer under it and its price at the right.
        visible.forEachIndexed { index, field ->
            if (index > 0 || feeCents != null) MtsDivider(color = MaterialTheme.colorScheme.outlineVariant)
            val answer = answers[field.id]!!
            val price = field.options.filter { it.id in answer.optionIds }.sumOf { it.priceCents }
            SummaryAnswer(field.title, extraAnswerText(field, answer), priceChange(price, currency))
        }
        if (total != null) {
            MtsDivider(Modifier.padding(vertical = MtsTheme.spacing.xs))
            SummaryLine(stringResource(Res.string.extras_total), money(total, currency), bold = true, modifier = Modifier.testTag("extras-total"))
        }
    }
}

@Composable
private fun SummaryAnswer(question: String, answer: String, price: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = MtsTheme.spacing.sm)) {
            Text(question, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(answer, style = MaterialTheme.typography.bodyMedium.emphasized())
        }
        if (price.isNotEmpty()) Text(price, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SummaryLine(label: String, value: String, bold: Boolean = false, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium.emphasizedIf(bold),
            modifier = Modifier.weight(1f).padding(end = MtsTheme.spacing.sm),
        )
        Text(value, style = MaterialTheme.typography.bodyMedium.emphasizedIf(bold))
    }
}

/** The total of the answers in one line, under the form: "Total: 95 €". Nothing without a fee and without prices. */
@Composable
fun RegistrationExtrasTotal(
    feeCents: Long?,
    currency: String,
    fields: List<RegistrationExtra>,
    answers: Map<String, RegistrationExtraAnswer>,
    /** The room over the line: the field above ends with its border, the total under it keeps room over its letters. */
    lineTop: Dp = MtsTheme.spacing.sm,
    /** Whether a line goes over the total. A form whose items are already parted by lines draws none. */
    line: Boolean = true,
) {
    val total = RegistrationExtras.totalCents(feeCents, fields, answers) ?: return
    // With air on both sides of the line, the same above and below (Ernesto, 16-dic-2026: "aquí falta aire").
    if (line) {
        MtsDivider(Modifier.padding(top = lineTop, bottom = if (lineTop > MtsTheme.spacing.xs) MtsTheme.spacing.xs else 0.dp))
        SummaryLine(stringResource(Res.string.extras_total), money(total, currency), bold = true, modifier = Modifier.testTag("extras-form-total"))
    } else {
        // In a screen-form the line is wide: the word and the amount go together in the middle, larger, so the eye
        // does not travel from one end to the other (Ernesto, 23-dic-2026).
        Text(
            "${stringResource(Res.string.extras_total)}: ${money(total, currency)}",
            style = MaterialTheme.typography.headlineSmall.emphasized().holdingTitle(),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("extras-form-total"),
        )
    }
}

/**
 * The line under the questions of a dialog whose items are sm apart, before what comes after them (Ernesto,
 * 16-dic-2026: "aquí falta aire"). It keeps the same room above and below whatever the last question ends in: the
 * empty band of the touch area of its options, the border of its field or the letters of a text. Nothing without
 * questions.
 */
@Composable
fun RegistrationExtrasEndLine(
    fields: List<RegistrationExtra>,
    answers: Map<String, RegistrationExtraAnswer>,
    lockedIds: Set<String> = emptySet(),
    showChangeUntil: Boolean = true,
) {
    val last = RegistrationExtras.visible(fields, answers).lastOrNull() ?: return
    val endsInText = last.id in lockedIds || (showChangeUntil && last.changeUntil != null)
    val spacing = MtsTheme.spacing
    val padding = when {
        endsInText -> PaddingValues(top = spacing.xs, bottom = spacing.xs)
        last.type == RegistrationExtraType.TEXT -> PaddingValues(top = spacing.sm, bottom = spacing.xs)
        else -> PaddingValues(bottom = spacing.sm + spacing.xxs)
    }
    MtsDivider(Modifier.padding(padding))
}
