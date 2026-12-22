package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ShortText
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistrations
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtra
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraOption
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraType
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtras
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.currencySymbol
import com.etologic.mahjongtournamentsuite.domain.model.moneyInput
import com.etologic.mahjongtournamentsuite.domain.model.parseMoneyCents
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.DateField
import com.etologic.mahjongtournamentsuite.presentation.components.FieldTitlesAbove
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedIconButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.MtsButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDivider
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDropdownMenu
import com.etologic.mahjongtournamentsuite.presentation.components.MtsOutlinedTextField
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSwitchRow
import com.etologic.mahjongtournamentsuite.presentation.components.SelectField
import com.etologic.mahjongtournamentsuite.presentation.components.TextWithInfo
import com.etologic.mahjongtournamentsuite.presentation.components.dialogVerticalScroll
import com.etologic.mahjongtournamentsuite.presentation.components.extraOptionLabel
import com.etologic.mahjongtournamentsuite.presentation.components.money
import com.etologic.mahjongtournamentsuite.presentation.components.moneyDecimalSeparator
import com.etologic.mahjongtournamentsuite.presentation.components.priceChange
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.formatLocalizedDate
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.regx_add
import mahjongtournamentsuite.adminapp.generated.resources.regx_add_option
import mahjongtournamentsuite.adminapp.generated.resources.regx_count_answers
import mahjongtournamentsuite.adminapp.generated.resources.regx_default
import mahjongtournamentsuite.adminapp.generated.resources.regx_default_none
import mahjongtournamentsuite.adminapp.generated.resources.regx_depends
import mahjongtournamentsuite.adminapp.generated.resources.regx_depends_always
import mahjongtournamentsuite.adminapp.generated.resources.regx_depends_on
import mahjongtournamentsuite.adminapp.generated.resources.regx_description
import mahjongtournamentsuite.adminapp.generated.resources.regx_edit
import mahjongtournamentsuite.adminapp.generated.resources.regx_edit_title
import mahjongtournamentsuite.adminapp.generated.resources.regx_info
import mahjongtournamentsuite.adminapp.generated.resources.regx_more_actions
import mahjongtournamentsuite.adminapp.generated.resources.regx_move_down
import mahjongtournamentsuite.adminapp.generated.resources.regx_move_up
import mahjongtournamentsuite.adminapp.generated.resources.regx_new_title
import mahjongtournamentsuite.adminapp.generated.resources.regx_notify
import mahjongtournamentsuite.adminapp.generated.resources.regx_option
import mahjongtournamentsuite.adminapp.generated.resources.regx_option_price
import mahjongtournamentsuite.adminapp.generated.resources.regx_price_hint
import mahjongtournamentsuite.adminapp.generated.resources.regx_price_hint_no_fee
import mahjongtournamentsuite.adminapp.generated.resources.regx_price_no
import mahjongtournamentsuite.adminapp.generated.resources.regx_price_yes
import mahjongtournamentsuite.adminapp.generated.resources.regx_question
import mahjongtournamentsuite.adminapp.generated.resources.regx_remove
import mahjongtournamentsuite.adminapp.generated.resources.regx_remove_message
import mahjongtournamentsuite.adminapp.generated.resources.regx_remove_option
import mahjongtournamentsuite.adminapp.generated.resources.regx_remove_title
import mahjongtournamentsuite.adminapp.generated.resources.regx_required
import mahjongtournamentsuite.adminapp.generated.resources.regx_save
import mahjongtournamentsuite.adminapp.generated.resources.regx_section
import mahjongtournamentsuite.adminapp.generated.resources.regx_sum_default
import mahjongtournamentsuite.adminapp.generated.resources.regx_sum_depends
import mahjongtournamentsuite.adminapp.generated.resources.regx_sum_many
import mahjongtournamentsuite.adminapp.generated.resources.regx_sum_one
import mahjongtournamentsuite.adminapp.generated.resources.regx_sum_required
import mahjongtournamentsuite.adminapp.generated.resources.regx_sum_text
import mahjongtournamentsuite.adminapp.generated.resources.regx_sum_until
import mahjongtournamentsuite.adminapp.generated.resources.regx_sum_yes_no
import mahjongtournamentsuite.adminapp.generated.resources.regx_type
import mahjongtournamentsuite.adminapp.generated.resources.regx_type_many
import mahjongtournamentsuite.adminapp.generated.resources.regx_type_one
import mahjongtournamentsuite.adminapp.generated.resources.regx_type_text
import mahjongtournamentsuite.adminapp.generated.resources.regx_type_yes_no
import mahjongtournamentsuite.adminapp.generated.resources.regx_until
import mahjongtournamentsuite.adminapp.generated.resources.regx_until_hint
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSegmentedButton as SegmentedButton

/**
 * The extra options of the form (the lunch, the dinner...), with how many people chose each answer. Who configures the
 * tournament adds, changes, orders and removes them. See docs/registrations.md, "Fee and extra options".
 */
@Composable
internal fun RegistrationExtrasPanel(
    data: AdminRegistrations,
    canConfigure: Boolean,
    busy: Boolean,
    onAdd: () -> Unit,
    onEdit: (RegistrationExtra) -> Unit,
    onMove: (RegistrationExtra, Int) -> Unit,
    onRemove: (RegistrationExtra) -> Unit,
) {
    val fields = data.settings.extras
    if (fields.isEmpty() && !canConfigure) return
    Column(Modifier.fillMaxWidth().padding(top = MtsTheme.spacing.lg).testTag("registration-extras")) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // What the options are for goes in the tooltip of the title, never as a text on the screen (Ernesto, 2026-12-20).
            TextWithInfo(
                stringResource(Res.string.regx_section),
                info = stringResource(Res.string.regx_info),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Start,
            )
            Spacer(Modifier.weight(1f))
            if (canConfigure) {
                LabeledIconButton(
                    text = stringResource(Res.string.regx_add),
                    icon = Icons.Default.Add,
                    enabled = !busy && fields.size < RegistrationExtra.MAX_FIELDS,
                    onClick = onAdd,
                    modifier = Modifier.testTag("registration-extras-add"),
                )
            }
        }
        // Without options there is no card: the explanation is in the tooltip of the title.
        if (fields.isNotEmpty()) {
            MtsCard(Modifier.fillMaxWidth().padding(top = MtsTheme.spacing.sm), style = MtsCardStyle.Inset) {
                Column(Modifier.padding(horizontal = MtsTheme.layout.cardPadding, vertical = MtsTheme.spacing.xs)) {
                    // The counts are of the people with a place or on the waiting list: a pending email is not a registration yet.
                    val answers = data.registrations.filter { it.status != RegistrationStatus.PENDING }.map { it.extras }
                    fields.forEachIndexed { index, field ->
                        if (index > 0) MtsDivider()
                        ExtraRow(
                            field = field,
                            fields = fields,
                            counts = extraCountsText(field, fields, answers),
                            currency = data.settings.currency,
                            canConfigure = canConfigure,
                            busy = busy,
                            first = index == 0,
                            last = index == fields.lastIndex,
                            onEdit = { onEdit(field) },
                            onMove = { onMove(field, it) },
                            onRemove = { onRemove(field) },
                        )
                    }
                }
            }
        }
    }
}

/** "Yes 11 · No 3", "Meat 5 · Fish 2", "9 answers". */
@Composable
internal fun extraCountsText(field: RegistrationExtra, fields: List<RegistrationExtra>, answers: List<Map<String, com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraAnswer>>): String {
    val counts = RegistrationExtras.counts(field, fields, answers)
    if (field.type == RegistrationExtraType.TEXT) return stringResource(Res.string.regx_count_answers, counts.first().second)
    return counts.map { (optionId, count) -> "${extraOptionLabel(field, optionId)} $count" }.joinToString(" · ")
}

private fun iconOf(type: RegistrationExtraType): ImageVector = when (type) {
    RegistrationExtraType.YES_NO -> Icons.Default.Check
    RegistrationExtraType.ONE -> Icons.Default.RadioButtonChecked
    RegistrationExtraType.MANY -> Icons.AutoMirrored.Filled.List
    RegistrationExtraType.TEXT -> Icons.AutoMirrored.Filled.ShortText
}

@Composable
private fun ExtraRow(
    field: RegistrationExtra,
    fields: List<RegistrationExtra>,
    counts: String,
    currency: String,
    canConfigure: Boolean,
    busy: Boolean,
    first: Boolean,
    last: Boolean,
    onEdit: () -> Unit,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    // The height of the row is the one of its texts and icon, plus the same room above and below: the menu button keeps
    // an empty touch area around its dots, which centred the short rows lower than the tall ones and left more room on
    // one side of the lines (Ernesto, 14-dic-2026: separators always symmetric). The button stays in the middle.
    val gap = MtsTheme.spacing.md
    val padding = MtsTheme.spacing.sm
    Layout(
        modifier = Modifier.fillMaxWidth().testTag("registration-extra-${field.id}"),
        content = {
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(iconOf(field.type), contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(18.dp.withTextScale()))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(field.title, style = MaterialTheme.typography.bodyLarge.emphasized())
                Text(extraSummary(field, fields, currency), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout.current) {
                    Text(counts, style = MaterialTheme.typography.bodySmall.emphasized(), modifier = Modifier.testTag("registration-extra-counts-${field.id}"))
                }
            }
            if (!com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout.current) {
                Text(
                    counts,
                    style = MaterialTheme.typography.bodyMedium.emphasized(),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(220.dp).testTag("registration-extra-counts-${field.id}"),
                )
            }
            if (canConfigure) {
                Box {
                    FocusedIconButton(onClick = { menu = true }, enabled = !busy, modifier = Modifier.testTag("registration-extra-menu-${field.id}")) {
                        Icon(Icons.Default.MoreVert, contentDescription = stringResource(Res.string.regx_more_actions, field.title))
                    }
                    MtsDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.regx_edit)) },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                menu = false
                                onEdit()
                            },
                        )
                        if (!first) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.regx_move_up)) },
                                leadingIcon = { Icon(Icons.Default.ArrowUpward, contentDescription = null) },
                                onClick = {
                                    menu = false
                                    onMove(-1)
                                },
                            )
                        }
                        if (!last) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.regx_move_down)) },
                                leadingIcon = { Icon(Icons.Default.ArrowDownward, contentDescription = null) },
                                onClick = {
                                    menu = false
                                    onMove(1)
                                },
                            )
                        }
                        MtsDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.regx_remove), color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                menu = false
                                onRemove()
                            },
                            modifier = Modifier.testTag("registration-extra-remove-${field.id}"),
                        )
                    }
                }
            }
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val spacing = gap.roundToPx()
        val icon = measurables[0].measure(loose)
        val others = measurables.drop(2).map { it.measure(loose) }
        val textWidth = (constraints.maxWidth - icon.width - others.sumOf { it.width } - spacing * (others.size + 1)).coerceAtLeast(0)
        val texts = measurables[1].measure(loose.copy(minWidth = textWidth, maxWidth = textWidth))
        val pad = padding.roundToPx()
        val content = maxOf(icon.height, texts.height, others.filterIndexed { index, _ -> index < others.size - (if (canConfigure) 1 else 0) }.maxOfOrNull { it.height } ?: 0)
        val height = maxOf(content + 2 * pad, others.lastOrNull()?.takeIf { canConfigure }?.height ?: 0)
        layout(constraints.maxWidth, height) {
            var x = 0
            icon.place(x, (height - icon.height) / 2)
            x += icon.width + spacing
            texts.place(x, (height - texts.height) / 2)
            x += texts.width + spacing
            others.forEach { placeable ->
                placeable.place(x, (height - placeable.height) / 2)
                x += placeable.width + spacing
            }
        }
    }
}

/** "Yes / No · Yes at first · No − 15 € · can change until 20 Apr", in the words of the organizer. */
@Composable
private fun extraSummary(field: RegistrationExtra, fields: List<RegistrationExtra>, currency: String): String {
    val parts = mutableListOf<String>()
    val withPrices = field.options.map { option ->
        val price = priceChange(option.priceCents, currency)
        listOf(extraOptionLabel(field, option.id), price).filter(String::isNotEmpty).joinToString(" ")
    }
    when (field.type) {
        RegistrationExtraType.YES_NO -> {
            parts += stringResource(Res.string.regx_sum_yes_no)
            field.options.filter { it.priceCents != 0L }.forEach { parts += "${extraOptionLabel(field, it.id)} ${priceChange(it.priceCents, currency)}" }
        }
        RegistrationExtraType.ONE -> parts += stringResource(Res.string.regx_sum_one, withPrices.joinToString(", "))
        RegistrationExtraType.MANY -> parts += stringResource(Res.string.regx_sum_many, withPrices.joinToString(", "))
        RegistrationExtraType.TEXT -> parts += stringResource(Res.string.regx_sum_text)
    }
    if (field.defaultOptionIds.isNotEmpty()) {
        parts += stringResource(Res.string.regx_sum_default, field.defaultOptionIds.map { extraOptionLabel(field, it) }.joinToString(", "))
    }
    if (field.required) parts += stringResource(Res.string.regx_sum_required)
    field.dependsOn?.let { parent -> fields.firstOrNull { it.id == parent } }?.let { parts += stringResource(Res.string.regx_sum_depends, it.title) }
    field.changeUntil?.let { parts += stringResource(Res.string.regx_sum_until, formatLocalizedDate(it, withYear = false)) }
    return parts.joinToString(" · ")
}

private class OptionDraft(val id: String, label: String, price: String) {
    var label by mutableStateOf(label)
    var price by mutableStateOf(price)
}

/**
 * Adds an extra option ([initial] null) or changes one: the question and its explanation, the type, the options and
 * what each one adds to the fee, the answer marked at first, the last day to change it, the question it depends on,
 * and whether it is required. A new option can send an email to the people already registered.
 */
@Composable
internal fun RegistrationExtraDialog(
    initial: RegistrationExtra?,
    fields: List<RegistrationExtra>,
    feeCents: Long?,
    currency: String,
    hasPeople: Boolean,
    onSave: (RegistrationExtra, notify: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val separator = moneyDecimalSeparator()
    fun priceText(cents: Long) = if (cents == 0L) "" else moneyInput(cents, separator)
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var type by remember { mutableStateOf(initial?.type ?: RegistrationExtraType.YES_NO) }
    var yesPrice by remember { mutableStateOf(priceText(initial?.option(RegistrationExtra.YES)?.priceCents ?: 0)) }
    var noPrice by remember { mutableStateOf(priceText(initial?.option(RegistrationExtra.NO)?.priceCents ?: 0)) }
    val options = remember {
        mutableStateListOf<OptionDraft>().apply {
            val list = initial?.options?.takeIf { initial.type == RegistrationExtraType.ONE || initial.type == RegistrationExtraType.MANY }
            if (list != null) list.forEach { add(OptionDraft(it.id, it.label, priceText(it.priceCents))) } else repeat(2) { add(OptionDraft(newOptionId(), "", "")) }
        }
    }
    var defaultId by remember { mutableStateOf(initial?.defaultOptionIds?.firstOrNull().orEmpty()) }
    var changeUntil by remember { mutableStateOf(initial?.changeUntil.orEmpty()) }
    var dependsOn by remember { mutableStateOf(initial?.dependsOn.orEmpty()) }
    var required by remember { mutableStateOf(initial?.required == true) }
    var notify by remember { mutableStateOf(initial == null && hasPeople) }
    // Only an earlier yes or no question can open this one.
    val parents = fields.takeWhile { it.id != initial?.id }.filter { it.type == RegistrationExtraType.YES_NO }
    val prices = listOf(yesPrice, noPrice) + options.map { it.price }
    val pricesValid = prices.all { it.isBlank() || parseMoneyCents(it) != null }
    val optionsValid = type == RegistrationExtraType.YES_NO ||
        type == RegistrationExtraType.TEXT ||
        (options.size >= 2 && options.all { it.label.isNotBlank() })
    val valid = title.isNotBlank() && pricesValid && optionsValid
    fun build(): RegistrationExtra {
        val cents = { text: String -> parseMoneyCents(text) ?: 0L }
        val builtOptions = when (type) {
            RegistrationExtraType.YES_NO -> RegistrationExtra.yesNoOptions(cents(yesPrice), cents(noPrice))
            RegistrationExtraType.TEXT -> emptyList()
            else -> options.map { RegistrationExtraOption(it.id, it.label.trim(), cents(it.price)) }
        }
        val defaults = when (type) {
            RegistrationExtraType.YES_NO -> listOf(defaultId).filter { it == RegistrationExtra.YES || it == RegistrationExtra.NO }
            RegistrationExtraType.ONE -> listOf(defaultId).filter { id -> id.isNotEmpty() && builtOptions.any { it.id == id } }
            else -> emptyList()
        }
        return RegistrationExtra(
            id = initial?.id.orEmpty(),
            title = title.trim(),
            description = description.trim(),
            type = type,
            options = builtOptions,
            defaultOptionIds = defaults,
            required = required,
            changeUntil = changeUntil.ifBlank { null },
            dependsOn = dependsOn.takeIf { id -> parents.any { it.id == id } },
        )
    }
    TrackedDialog(if (initial == null) "AddRegistrationExtra" else "EditRegistrationExtra") {
        // Each field has its title above it, as in the forms (Ernesto, 2026-12-02).
        FieldTitlesAbove {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { ClosableDialogTitle(stringResource(if (initial == null) Res.string.regx_new_title else Res.string.regx_edit_title), onClose = onDismiss) },
                text = {
                    Column(Modifier.dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                        MtsOutlinedTextField(
                            value = title,
                            onValueChange = { title = it.take(RegistrationExtra.MAX_TITLE_LENGTH) },
                            title = stringResource(Res.string.regx_question),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            fieldModifier = Modifier.testTag("registration-extra-title"),
                        )
                        MtsOutlinedTextField(
                            value = description,
                            onValueChange = { description = it.take(RegistrationExtra.MAX_DESCRIPTION_LENGTH) },
                            title = stringResource(Res.string.regx_description),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        val types = listOf(
                            RegistrationExtraType.YES_NO to Res.string.regx_type_yes_no,
                            RegistrationExtraType.ONE to Res.string.regx_type_one,
                            RegistrationExtraType.MANY to Res.string.regx_type_many,
                            RegistrationExtraType.TEXT to Res.string.regx_type_text,
                        )
                        // On a phone the four types do not fit in a row of buttons: a menu shows their whole names (Ernesto, 29-nov).
                        if (LocalCompactLayout.current) {
                            SelectField(
                                label = stringResource(Res.string.regx_type),
                                options = types.map { (value, label) -> value to stringResource(label) },
                                selected = type,
                                onSelect = {
                                    type = it
                                    defaultId = ""
                                },
                                modifier = Modifier.fillMaxWidth().testTag("registration-extra-type"),
                            )
                        } else {
                            Text(stringResource(Res.string.regx_type), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                                types.forEachIndexed { index, (value, label) ->
                                    SegmentedButton(
                                        selected = type == value,
                                        onClick = {
                                            type = value
                                            defaultId = ""
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(index, types.size),
                                        modifier = Modifier.testTag("registration-extra-type-${value.name}"),
                                        icon = {},
                                    ) { Text(stringResource(label), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium) }
                                }
                            }
                        }
                        // What a price does, in the info icon of each price (Ernesto, 14-dic-2026: no explanatory text on screen).
                        val priceHint = if (feeCents != null) stringResource(Res.string.regx_price_hint, money(feeCents, currency)) else stringResource(Res.string.regx_price_hint_no_fee)
                        when (type) {
                            // The fields line up at the bottom when one title takes two lines.
                            RegistrationExtraType.YES_NO -> Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                                PriceField(stringResource(Res.string.regx_price_yes), yesPrice, { yesPrice = it }, currency, Modifier.weight(1f), "registration-extra-price-yes", priceHint)
                                PriceField(stringResource(Res.string.regx_price_no), noPrice, { noPrice = it }, currency, Modifier.weight(1f), "registration-extra-price-no", priceHint)
                            }
                            RegistrationExtraType.ONE, RegistrationExtraType.MANY -> {
                                options.forEachIndexed { index, option ->
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                                        MtsOutlinedTextField(
                                            value = option.label,
                                            onValueChange = { option.label = it.take(RegistrationExtra.MAX_OPTION_LENGTH) },
                                            title = stringResource(Res.string.regx_option, index + 1),
                                            singleLine = true,
                                            modifier = Modifier.weight(1.4f),
                                            fieldModifier = Modifier.testTag("registration-extra-option-$index"),
                                        )
                                        PriceField(stringResource(Res.string.regx_option_price), option.price, { option.price = it }, currency, Modifier.weight(1f), "registration-extra-option-price-$index", priceHint)
                                        FocusedIconButton(onClick = { options.removeAt(index) }, enabled = options.size > 2) {
                                            Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.regx_remove_option))
                                        }
                                    }
                                }
                                if (options.size < RegistrationExtra.MAX_OPTIONS) {
                                    FocusedTextButton(onClick = { options.add(OptionDraft(newOptionId(), "", "")) }, modifier = Modifier.testTag("registration-extra-add-option")) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp.withTextScale()))
                                        ButtonText(stringResource(Res.string.regx_add_option), modifier = Modifier.padding(start = MtsTheme.spacing.sm))
                                    }
                                }
                            }
                            RegistrationExtraType.TEXT -> Unit
                        }
                        if (type == RegistrationExtraType.YES_NO || type == RegistrationExtraType.ONE) {
                            val choices = listOf("") + if (type == RegistrationExtraType.YES_NO) listOf(RegistrationExtra.YES, RegistrationExtra.NO) else options.map { it.id }.filter(String::isNotEmpty)
                            val draft = build()
                            val none = stringResource(Res.string.regx_default_none)
                            val labels = choices.map { id -> id to if (id.isEmpty()) none else extraOptionLabel(draft, id).ifBlank { "—" } }
                            SelectField(
                                label = stringResource(Res.string.regx_default),
                                options = labels,
                                selected = defaultId.takeIf { it in choices } ?: "",
                                onSelect = { defaultId = it },
                                modifier = Modifier.fillMaxWidth().testTag("registration-extra-default"),
                            )
                        }
                        DateField(
                            label = stringResource(Res.string.regx_until),
                            value = changeUntil,
                            onChange = { changeUntil = it },
                            modifier = Modifier.fillMaxWidth(),
                            info = stringResource(Res.string.regx_until_hint),
                        )
                        if (parents.isNotEmpty()) {
                            val always = stringResource(Res.string.regx_depends_always)
                            val labels = listOf("" to always) + parents.map { it.id to stringResource(Res.string.regx_depends_on, it.title) }
                            SelectField(
                                label = stringResource(Res.string.regx_depends),
                                options = labels,
                                selected = dependsOn.takeIf { id -> labels.any { it.first == id } } ?: "",
                                onSelect = { dependsOn = it },
                                modifier = Modifier.fillMaxWidth().testTag("registration-extra-depends"),
                            )
                        }
                        MtsSwitchRow(checked = required, onCheckedChange = { required = it }, modifier = Modifier.fillMaxWidth().testTag("registration-extra-required")) {
                            Text(stringResource(Res.string.regx_required), modifier = Modifier.weight(1f))
                        }
                        if (initial == null && hasPeople) {
                            MtsSwitchRow(checked = notify, onCheckedChange = { notify = it }, modifier = Modifier.fillMaxWidth().testTag("registration-extra-notify")) {
                                Text(stringResource(Res.string.regx_notify), modifier = Modifier.weight(1f))
                            }
                        }
                        MtsDialogScrollButtons {
                            FocusedButton(enabled = valid, onClick = { onSave(build(), notify) }, buttonModifier = Modifier.testTag("registration-extra-save")) {
                                ButtonText(stringResource(Res.string.regx_save))
                            }
                        }
                    }
                },
                confirmButton = ButtonsInContent,
            )
        }
    }
}

@Composable
private fun PriceField(label: String, value: String, onChange: (String) -> Unit, currency: String, modifier: Modifier, tag: String, info: String? = null) {
    MtsOutlinedTextField(
        info = info,
        value = value,
        onValueChange = { typed -> onChange(typed.filter { it.isDigit() || it == ',' || it == '.' || it == '-' }.take(10)) },
        title = label,
        // The symbol of the currency, never its code (Ernesto, 14-dic-2026).
        suffix = { Text(currencySymbol(currency)) },
        isError = value.isNotBlank() && parseMoneyCents(value) == null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
        modifier = modifier,
        fieldModifier = Modifier.testTag(tag),
    )
}

/** Confirms the removal of an extra option. */
@Composable
internal fun RemoveRegistrationExtraDialog(field: RegistrationExtra, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    TrackedDialog("RemoveRegistrationExtra") {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { ClosableDialogTitle(stringResource(Res.string.regx_remove_title), onClose = onDismiss) },
            text = { MtsDialogText(stringResource(Res.string.regx_remove_message, field.title)) },
            confirmButton = {
                MtsDialogButtons {
                    FocusedButton(onClick = onConfirm, colors = MtsButtons.destructiveColors(), modifier = Modifier.testTag("registration-extra-remove-confirm")) {
                        ButtonText(stringResource(Res.string.regx_remove))
                    }
                }
            },
        )
    }
}

/** The id of a new option: the server keeps it, so the answer marked at first can point at it before it is saved. */
private fun newOptionId(): String = (1..10).map { "abcdefghijklmnopqrstuvwxyz0123456789"[kotlin.random.Random.nextInt(36)] }.joinToString("")
