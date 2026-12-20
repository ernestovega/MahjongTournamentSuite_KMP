package com.etologic.mahjongtournamentsuite.presentation.screen

import com.etologic.mahjongtournamentsuite.presentation.components.BusyButtonText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.rememberLazyListState
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsOutlinedTextField
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.dialogFullBleed
import com.etologic.mahjongtournamentsuite.presentation.components.dialogListPadding
import com.etologic.mahjongtournamentsuite.presentation.components.scrollIndicators
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.presentation.components.MtsButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.email
import mahjongtournamentsuite.adminapp.generated.resources.email_dialog_hidden_hint
import mahjongtournamentsuite.adminapp.generated.resources.email_invalid
import mahjongtournamentsuite.adminapp.generated.resources.emails_are_missing
import mahjongtournamentsuite.adminapp.generated.resources.remove_email
import mahjongtournamentsuite.adminapp.generated.resources.these_players_have_no_email
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton as OutlinedButton

internal val EMAIL_PATTERN = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

/**
 * Sets the pending email of one slot. [currentEmail] is null when the user may not read it: editors see no emails,
 * so the dialog starts empty and says so. [onSave] gets the new email. [onRemove] clears it, and it shows only when the slot has one.
 * [confirmLabel] is "Save", or "Invite" when the dialog opens from the Invite action of a slot with no email.
 */
@Composable
internal fun SlotEmailDialog(
    playerName: String,
    currentEmail: String?,
    hasEmail: Boolean,
    confirmLabel: String,
    busy: Boolean,
    onSave: (String) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    var email by remember { mutableStateOf(currentEmail.orEmpty()) }
    var pressed by remember { mutableStateOf<String?>(null) }
    val focus = remember { FocusRequester() }
    val valid = email.trim().matches(EMAIL_PATTERN)
    LaunchedEffect(Unit) { focus.requestFocus() }

    TrackedDialog("EmailDialog") {
        AlertDialog(
            modifier = Modifier.appFocusGroup().padding(16.dp).widthIn(max = 560.dp).fillMaxWidth(),
            properties = DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = onDismiss,
            // The name goes under the title, smaller: a long name in the title took three lines on a phone.
            title = { ClosableDialogTitle(stringResource(Res.string.email), subtitle = playerName, onClose = onDismiss) },
            text = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MtsOutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                        singleLine = true,
                        label = { Text(stringResource(Res.string.email)) },
                        isError = email.isNotBlank() && !valid,
                        supportingText = { if (email.isNotBlank() && !valid) Text(stringResource(Res.string.email_invalid)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        // Why a saved email does not show, in a tooltip (Ernesto, 14-dic-2026: no explanatory text on screen).
                        info = if (currentEmail == null && hasEmail) stringResource(Res.string.email_dialog_hidden_hint) else null,
                    )
                }
            },
            confirmButton = {
                MtsDialogButtons {
                    // The pressed button shows the spinner; the other one waits, off (busy-confirm-buttons).
                    Button(
                        enabled = valid && (!busy || pressed == "save"),
                        onClick = {
                            if (!busy) {
                                pressed = "save"
                                onSave(email.trim())
                            }
                        },
                    ) { BusyButtonText(confirmLabel, busy = busy && pressed == "save") }
                    if (hasEmail) {
                        OutlinedButton(
                            enabled = !busy || pressed == "remove",
                            onClick = {
                                if (!busy) {
                                    pressed = "remove"
                                    onRemove()
                                }
                            },
                            colors = MtsButtons.destructiveOutlinedColors(),
                            border = MtsButtons.destructiveBorder(!busy || pressed == "remove"),
                        ) { BusyButtonText(stringResource(Res.string.remove_email), busy = busy && pressed == "remove") }
                    }
                }
            },
        )
    }
}

/**
 * Asks for the emails of players that have no account and no email. A player left blank is skipped.
 * The result maps the player number to the typed email.
 */
@Composable
internal fun MissingEmailsDialog(
    players: List<TournamentPlayer>,
    nameOf: (TournamentPlayer) -> String,
    busy: Boolean,
    confirmLabel: String,
    onConfirm: (Map<Int, String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var emails by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    val firstFocus = remember { FocusRequester() }
    val filled = emails.mapValues { it.value.trim() }.filterValues { it.isNotEmpty() }
    val allValid = filled.values.all { it.matches(EMAIL_PATTERN) }
    LaunchedEffect(Unit) { firstFocus.requestFocus() }

    TrackedDialog("EmailsAreMissing") {
        AlertDialog(
            modifier = Modifier.appFocusGroup().padding(16.dp).widthIn(max = 560.dp).fillMaxWidth(),
            properties = DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = onDismiss,
            title = { ClosableDialogTitle(stringResource(Res.string.emails_are_missing), onClose = onDismiss) },
            text = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(Res.string.these_players_have_no_email))
                    val emailsState = rememberLazyListState()
                    LazyColumn(
                        // The list reaches the sides of the dialog, so its shadows take the whole width; the margins go inside.
                        Modifier.fillMaxWidth().heightIn(max = 360.dp).dialogFullBleed().scrollIndicators(emailsState, scrollbar = MtsScrollbar.Overlay),
                        state = emailsState,
                        contentPadding = dialogListPadding(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(players, key = { it.id }) { slot ->
                            val value = emails[slot.id].orEmpty()
                            OutlinedTextField(
                                value = value,
                                onValueChange = { emails = emails + (slot.id to it) },
                                modifier = Modifier.fillMaxWidth().then(if (slot == players.first()) Modifier.focusRequester(firstFocus) else Modifier),
                                singleLine = true,
                                label = { Text("${slot.id} · ${nameOf(slot)}") },
                                isError = value.isNotBlank() && !value.trim().matches(EMAIL_PATTERN),
                                // Same message as the single email dialog, so the user knows why the field is red.
                                supportingText = if (value.isNotBlank() && !value.trim().matches(EMAIL_PATTERN)) {
                                    { Text(stringResource(Res.string.email_invalid)) }
                                } else {
                                    null
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            )
                        }
                        item {
                            MtsDialogScrollButtons {
                                Button(enabled = filled.isNotEmpty() && allValid, onClick = { if (!busy) onConfirm(filled) }) {
                                    BusyButtonText("$confirmLabel (${filled.size})", busy = busy)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}
