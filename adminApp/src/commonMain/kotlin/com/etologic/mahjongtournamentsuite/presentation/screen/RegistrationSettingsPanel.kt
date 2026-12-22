package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistrations
import com.etologic.mahjongtournamentsuite.domain.model.REGISTRATION_CURRENCIES
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationPhase
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.currencySymbol
import com.etologic.mahjongtournamentsuite.domain.model.moneyInput
import com.etologic.mahjongtournamentsuite.domain.model.parseMoneyCents
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.DateField
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton
import com.etologic.mahjongtournamentsuite.presentation.components.InfoTip
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDivider
import com.etologic.mahjongtournamentsuite.presentation.components.SelectField
import com.etologic.mahjongtournamentsuite.presentation.components.money
import com.etologic.mahjongtournamentsuite.presentation.components.moneyDecimalSeparator
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.formatLocalizedDate
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.cancel
import mahjongtournamentsuite.adminapp.generated.resources.reg_close_action
import mahjongtournamentsuite.adminapp.generated.resources.reg_closes_label
import mahjongtournamentsuite.adminapp.generated.resources.reg_closes_on_optional
import mahjongtournamentsuite.adminapp.generated.resources.reg_closes_until
import mahjongtournamentsuite.adminapp.generated.resources.reg_copy
import mahjongtournamentsuite.adminapp.generated.resources.reg_draw
import mahjongtournamentsuite.adminapp.generated.resources.reg_draw_needs_close
import mahjongtournamentsuite.adminapp.generated.resources.reg_edit
import mahjongtournamentsuite.adminapp.generated.resources.reg_link_label
import mahjongtournamentsuite.adminapp.generated.resources.reg_link_name
import mahjongtournamentsuite.adminapp.generated.resources.reg_no_close_date
import mahjongtournamentsuite.adminapp.generated.resources.reg_open_action
import mahjongtournamentsuite.adminapp.generated.resources.reg_places_label
import mahjongtournamentsuite.adminapp.generated.resources.reg_places_optional
import mahjongtournamentsuite.adminapp.generated.resources.reg_places_value
import mahjongtournamentsuite.adminapp.generated.resources.reg_places_value_no_limit
import mahjongtournamentsuite.adminapp.generated.resources.reg_save
import mahjongtournamentsuite.adminapp.generated.resources.reg_state_closed
import mahjongtournamentsuite.adminapp.generated.resources.reg_state_open
import mahjongtournamentsuite.adminapp.generated.resources.reg_status_closed_detail
import mahjongtournamentsuite.adminapp.generated.resources.reg_status_label
import mahjongtournamentsuite.adminapp.generated.resources.reg_waiting_and_pending
import mahjongtournamentsuite.adminapp.generated.resources.regx_currency
import mahjongtournamentsuite.adminapp.generated.resources.regx_fee_detail
import mahjongtournamentsuite.adminapp.generated.resources.regx_fee_field
import mahjongtournamentsuite.adminapp.generated.resources.regx_fee_label
import mahjongtournamentsuite.adminapp.generated.resources.regx_fee_none
import mahjongtournamentsuite.adminapp.generated.resources.regx_includes_field
import mahjongtournamentsuite.adminapp.generated.resources.regx_includes_info
import mahjongtournamentsuite.adminapp.generated.resources.regx_includes_label
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton as OutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.tabMovesFocus

/**
 * The settings of the registrations as the rows of one card: status (with Close/Open and Make the draw), places, last
 * day and link. Each row says in words what its value means. Change turns the value of its row into its field.
 */
@Composable
internal fun RegistrationSettingsPanel(
    data: AdminRegistrations,
    editing: RegistrationSettingField?,
    busy: Boolean,
    canConfigure: Boolean,
    onEdit: (RegistrationSettingField) -> Unit,
    onCancel: () -> Unit,
    onSave: (RegistrationSettings) -> Unit,
    onCopyLink: () -> Unit,
    onDraw: () -> Unit,
    onSaveFee: (feeCents: Long?, currency: String, includes: List<String>) -> Unit = { _, _, _ -> },
) {
    val settings = data.settings
    val compact = LocalCompactLayout.current
    val pending = data.registrations.count { it.status == RegistrationStatus.PENDING }
    val changeButton: @Composable (RegistrationSettingField, String) -> Unit = { field, tag ->
        if (canConfigure && editing != field) {
            LabeledIconButton(
                text = stringResource(Res.string.reg_edit),
                icon = Icons.Default.Edit,
                enabled = !busy,
                onClick = { onEdit(field) },
                modifier = Modifier.testTag(tag),
            )
        }
    }
    MtsCard(Modifier.fillMaxWidth(), style = MtsCardStyle.Inset) {
        Column(Modifier.padding(horizontal = MtsTheme.layout.cardPadding, vertical = MtsTheme.spacing.xs)) {
            // After the draw the registrations are over: only the fee stays, for the extra options and the payments.
            if (data.drawPending) {
                // Status: open or closed, what that means, and the two steps that follow: close, and make the draw.
                SettingRow(
                    label = stringResource(Res.string.reg_status_label),
                    actions = {
                        if (canConfigure) {
                            LabeledIconButton(
                                text = stringResource(if (settings.isOpen) Res.string.reg_close_action else Res.string.reg_open_action),
                                icon = if (settings.isOpen) Icons.Default.Lock else Icons.Default.LockOpen,
                                enabled = !busy,
                                onClick = { onSave(settings.copy(status = if (settings.isOpen) RegistrationPhase.CLOSED else RegistrationPhase.OPEN)) },
                                modifier = Modifier.testTag("registrations-toggle-status"),
                            )
                        }
                    },
                ) {
                    val color = if (settings.isOpen) MtsTheme.colors.link else MaterialTheme.colorScheme.onSurfaceVariant
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                        Text(
                            stringResource(if (settings.isOpen) Res.string.reg_state_open else Res.string.reg_state_closed),
                            style = MaterialTheme.typography.titleSmall.emphasized(),
                            color = color,
                            modifier = Modifier.testTag("registrations-status-value"),
                        )
                    }
                    SettingDetail(stringResource(if (settings.isOpen) Res.string.reg_draw_needs_close else Res.string.reg_status_closed_detail))
                    if (canConfigure && !settings.isOpen) {
                        OutlinedButton(onClick = onDraw, enabled = !busy, modifier = Modifier.padding(top = MtsTheme.spacing.xs)) {
                            Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp.withTextScale()))
                            ButtonText(stringResource(Res.string.reg_draw), modifier = Modifier.padding(start = MtsTheme.spacing.sm))
                        }
                    }
                }
                MtsDivider()
                SettingRow(
                    label = stringResource(Res.string.reg_places_label),
                    actions = { changeButton(RegistrationSettingField.PLACES, "registrations-edit-places") },
                ) {
                    if (editing == RegistrationSettingField.PLACES && canConfigure) {
                        var places by remember { mutableStateOf(settings.maxPlayers?.toString().orEmpty()) }
                        InlineEditor(onCancel = onCancel, onSave = { onSave(settings.copy(maxPlayers = places.toIntOrNull())) }) {
                            OutlinedTextField(
                                value = places,
                                onValueChange = { typed -> places = typed.filter(Char::isDigit).take(4) },
                                label = { Text(stringResource(Res.string.reg_places_optional)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("registrations-places-field"),
                            )
                        }
                    } else {
                        val max = settings.maxPlayers
                        Text(
                            if (max == null) {
                                stringResource(Res.string.reg_places_value_no_limit, settings.confirmed)
                            } else {
                                stringResource(Res.string.reg_places_value, settings.confirmed, max)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.testTag("registrations-places-value"),
                        )
                        SettingDetail(stringResource(Res.string.reg_waiting_and_pending, settings.waiting, pending), Modifier.testTag("registrations-waiting-value"))
                    }
                }
                MtsDivider()
                SettingRow(
                    label = stringResource(Res.string.reg_closes_label),
                    actions = { changeButton(RegistrationSettingField.CLOSES_ON, "registrations-edit-closes") },
                ) {
                    if (editing == RegistrationSettingField.CLOSES_ON && canConfigure) {
                        var closesOn by remember { mutableStateOf(settings.closesOn.orEmpty()) }
                        InlineEditor(onCancel = onCancel, onSave = { onSave(settings.copy(closesOn = closesOn.ifBlank { null })) }) {
                            DateField(
                                label = stringResource(Res.string.reg_closes_on_optional),
                                value = closesOn,
                                onChange = { closesOn = it },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    } else {
                        val closesOn = settings.closesOn
                        Text(
                            if (closesOn == null) stringResource(Res.string.reg_no_close_date) else stringResource(Res.string.reg_closes_until, formatLocalizedDate(closesOn)),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
                MtsDivider()
            }
            FeeRow(settings, editing == RegistrationSettingField.FEE && canConfigure, onCancel, onSaveFee) { changeButton(RegistrationSettingField.FEE, "registrations-edit-fee") }
            if (data.drawPending && (data.publicLink.isNotBlank() || editing == RegistrationSettingField.LINK)) {
                MtsDivider()
                SettingRow(
                    label = stringResource(Res.string.reg_link_label),
                    actions = {
                        if (editing != RegistrationSettingField.LINK) {
                            LabeledIconButton(
                                text = stringResource(Res.string.reg_copy),
                                icon = Icons.Default.ContentCopy,
                                onClick = onCopyLink,
                                modifier = Modifier.testTag("registrations-copy-link"),
                            )
                        }
                        changeButton(RegistrationSettingField.LINK, "registrations-edit-link")
                    },
                ) {
                    if (editing == RegistrationSettingField.LINK && canConfigure) {
                        var slug by remember { mutableStateOf(settings.slug) }
                        InlineEditor(onCancel = onCancel, saveEnabled = slug.isNotBlank(), onSave = { onSave(settings.copy(slug = slug)) }) {
                            OutlinedTextField(
                                value = slug,
                                onValueChange = { typed -> slug = typed.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '-' }.take(40) },
                                label = { Text(stringResource(Res.string.reg_link_name)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("registrations-slug-field"),
                            )
                        }
                    } else {
                        SelectionContainer {
                            Text(
                                data.publicLink,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MtsTheme.colors.link,
                                maxLines = if (compact) 2 else 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("registrations-link-value"),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The fee of the registration: informative, the people see it and their total with the extra options. */
@Composable
private fun FeeRow(
    settings: RegistrationSettings,
    editing: Boolean,
    onCancel: () -> Unit,
    onSave: (Long?, String, List<String>) -> Unit,
    actions: @Composable () -> Unit,
) {
    SettingRow(label = stringResource(Res.string.regx_fee_label), actions = actions) {
        if (editing) {
            val separator = moneyDecimalSeparator()
            var amount by remember { mutableStateOf(settings.feeCents?.let { moneyInput(it, separator) }.orEmpty()) }
            var currency by remember { mutableStateOf(settings.currency) }
            // What the fee includes, one line each (Ernesto, 22-dic-2026): the players see it under the fee.
            var includes by remember { mutableStateOf(settings.includes.joinToString("\n")) }
            val cents = parseMoneyCents(amount)
            val lines = feeIncludeLines(includes)
            val valid = (amount.isBlank() || (cents != null && cents >= 0)) && lines.size <= MAX_FEE_INCLUDES && lines.all { it.length <= MAX_FEE_INCLUDE_LENGTH }
            InlineEditor(onCancel = onCancel, saveEnabled = valid, onSave = { onSave(if (amount.isBlank()) null else cents, currency, lines) }) {
                Row(horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm), verticalAlignment = Alignment.Top) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { typed -> amount = typed.filter { it.isDigit() || it == ',' || it == '.' }.take(10) },
                        label = { Text(stringResource(Res.string.regx_fee_field)) },
                        isError = !valid,
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("registrations-fee-field"),
                    )
                    SelectField(
                        label = stringResource(Res.string.regx_currency),
                        // The symbol first, and the code to tell ¥ of Japan from ¥ of China (Ernesto, 14-dic-2026: symbols, not codes).
                        options = (REGISTRATION_CURRENCIES + listOf(currency)).distinct().map { code -> code to currencySymbol(code).let { if (it == code) code else "$it $code" } },
                        selected = currency,
                        onSelect = { currency = it },
                        modifier = Modifier.width(140.dp).testTag("registrations-currency-field"),
                    )
                }
                OutlinedTextField(
                    value = includes,
                    onValueChange = { includes = it },
                    label = { Text(stringResource(Res.string.regx_includes_field)) },
                    isError = lines.size > MAX_FEE_INCLUDES || lines.any { it.length > MAX_FEE_INCLUDE_LENGTH },
                    trailingIcon = { InfoTip(stringResource(Res.string.regx_includes_info)) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().tabMovesFocus().testTag("registrations-includes-field"),
                )
            }
        } else {
            val fee = settings.feeCents
            Text(
                if (fee == null) stringResource(Res.string.regx_fee_none) else money(fee, settings.currency),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.testTag("registrations-fee-value"),
            )
            SettingDetail(stringResource(Res.string.regx_fee_detail))
            if (settings.includes.isNotEmpty()) {
                Text(
                    stringResource(Res.string.regx_includes_label),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = MtsTheme.spacing.sm),
                )
                settings.includes.forEach { line ->
                    Text("• $line", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("registrations-includes-value"))
                }
            }
        }
    }
}

/**
 * One row of the settings. A wide screen has the title in a column of its own, the value beside it and the buttons at
 * the end; a phone has the title and the buttons in one line and the value under them.
 */
@Composable
private fun SettingRow(label: String, actions: @Composable () -> Unit, value: @Composable () -> Unit) {
    val title: @Composable (Modifier) -> Unit = { modifier ->
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
    }
    if (LocalCompactLayout.current) {
        // The title shares its line with the buttons, and the value goes under them. The title sits in the middle of
        // the line, with room above it that grows with the letters, like the empty space under the last line of the
        // value does: with big letters the title filled the line and came close to the line above, while the value
        // kept its margin below (Ernesto, 14-dic-2026: separators always symmetric).
        val minLine = 40.dp
        val bottom = MtsTheme.spacing.sm + MtsTheme.spacing.xs
        Layout(
            content = {
                title(Modifier)
                Row(verticalAlignment = Alignment.CenterVertically) { actions() }
                Column(Modifier.fillMaxWidth()) { value() }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { measurables, constraints ->
            val width = constraints.maxWidth
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            val actionsPlaceable = measurables[1].measure(loose)
            val titlePlaceable = measurables[0].measure(loose.copy(maxWidth = (width - actionsPlaceable.width).coerceAtLeast(0)))
            val valuePlaceable = measurables[2].measure(loose.copy(minWidth = width, maxWidth = width))
            val titleHeight = titlePlaceable.height
            val gap = maxOf((maxOf(minLine.roundToPx(), actionsPlaceable.height) - titleHeight) / 2, titleHeight * 3 / 8)
            val line = titleHeight + 2 * gap
            val height = line + valuePlaceable.height + bottom.roundToPx()
            layout(width, height) {
                titlePlaceable.place(0, gap)
                actionsPlaceable.place(width - actionsPlaceable.width, (line - actionsPlaceable.height) / 2)
                valuePlaceable.place(0, line)
            }
        }
    } else {
        // The height of the row is the one of its texts, plus the same room above and below: the buttons keep an empty
        // touch area around their word, which centred the short rows lower than the tall ones and left more room on
        // one side of the lines (Ernesto, 14-dic-2026: separators always symmetric). The buttons stay in the middle,
        // their touch area reaching into that room.
        val padding = MtsTheme.spacing.md
        Layout(
            content = {
                title(Modifier.width(SettingTitleWidth))
                Column { value() }
                Row(verticalAlignment = Alignment.CenterVertically) { actions() }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { measurables, constraints ->
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            val titlePlaceable = measurables[0].measure(loose)
            val actionsPlaceable = measurables[2].measure(loose)
            val valueWidth = (constraints.maxWidth - titlePlaceable.width - actionsPlaceable.width).coerceAtLeast(0)
            val valuePlaceable = measurables[1].measure(loose.copy(minWidth = valueWidth, maxWidth = valueWidth))
            val content = maxOf(titlePlaceable.height, valuePlaceable.height, SettingMinTextHeight.roundToPx())
            val pad = padding.roundToPx()
            val height = content + 2 * pad
            layout(constraints.maxWidth, height) {
                titlePlaceable.place(0, pad + (content - titlePlaceable.height) / 2)
                valuePlaceable.place(titlePlaceable.width, pad + (content - valuePlaceable.height) / 2)
                actionsPlaceable.place(constraints.maxWidth - actionsPlaceable.width, (height - actionsPlaceable.height) / 2)
            }
        }
    }
}

/** The column of the titles of the settings on a wide screen. */
private val SettingTitleWidth = 200.dp

/** A row of the settings is never lower than one line of text, so a button alone in it keeps its room. */
private val SettingMinTextHeight = 24.dp

@Composable
private fun SettingDetail(text: String, modifier: Modifier = Modifier) {
    // Its small letters keep less empty space under their last line than the value does: with big letters a row that
    // ends in a detail gets it back, so the line under it keeps the same room on both sides (Ernesto, 14-dic-2026).
    val extra = DetailExtraRoomPerScale * (LocalDensity.current.fontScale - 1f).coerceAtLeast(0f)
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier.padding(bottom = extra))
}

/** The room added under a detail for each 100 % of letters over the normal size. */
private val DetailExtraRoomPerScale = 8.dp

/** The field of a setting with its own Cancel and Save. */
@Composable
private fun InlineEditor(onCancel: () -> Unit, onSave: () -> Unit, saveEnabled: Boolean = true, field: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = MtsTheme.spacing.xs), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
        field()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            FocusedTextButton(onClick = onCancel) {
                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp.withTextScale()))
                ButtonText(stringResource(Res.string.cancel), modifier = Modifier.padding(start = MtsTheme.spacing.sm))
            }
            FocusedButton(onClick = onSave, enabled = saveEnabled, modifier = Modifier.testTag("registrations-save-setting")) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp.withTextScale()))
                ButtonText(stringResource(Res.string.reg_save), modifier = Modifier.padding(start = MtsTheme.spacing.sm))
            }
        }
    }
}

/** At most this many lines say what the fee includes, as the server takes them. */
internal const val MAX_FEE_INCLUDES = 12

/** The longest line of what the fee includes. */
internal const val MAX_FEE_INCLUDE_LENGTH = 80

/** The lines of what the fee includes, as the organizer typed them: one per line, without the empty ones. */
internal fun feeIncludeLines(text: String): List<String> = text.lines().map { it.trim().replace(Regex("\\s+"), " ") }.filter(String::isNotEmpty)
