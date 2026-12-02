package com.etologic.mahjongtournamentsuite.presentation.components

import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryDialogChoice
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.telemetry.rememberDialogChoiceTracking
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.cancel
import mahjongtournamentsuite.adminapp.generated.resources.discard
import mahjongtournamentsuite.adminapp.generated.resources.save
import mahjongtournamentsuite.adminapp.generated.resources.unsaved_changes
import mahjongtournamentsuite.adminapp.generated.resources.you_have_unsaved_changes_save_them
import org.jetbrains.compose.resources.stringResource

@Composable
fun UnsavedChangesDialog(
    isSaving: Boolean,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onCancel: () -> Unit,
    /** The text of the save button: Save, or Create in a new tournament. */
    saveLabel: String? = null,
) {
    val saveFocusRequester = remember { FocusRequester() }
    val cancelFocusRequester = remember { FocusRequester() }
    val discardFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        saveFocusRequester.requestFocus()
    }

    val choose = rememberDialogChoiceTracking("UnsavedChanges")
    TrackedDialog("UnsavedChanges") {
        AlertDialog(
            modifier = Modifier.appFocusGroup(),
            onDismissRequest = {
                if (!isSaving) {
                    choose(TelemetryDialogChoice.CANCEL)
                    onCancel()
                }
            },
            title = { MtsDialogTitle(stringResource(Res.string.unsaved_changes)) },
            text = { MtsDialogText(stringResource(Res.string.you_have_unsaved_changes_save_them)) },
            confirmButton = {
                MtsDialogButtons {
                    FocusedButton(
                        enabled = !isSaving,
                        onClick = {
                            choose(TelemetryDialogChoice.SAVE)
                            onSave()
                        },
                        focusRequester = saveFocusRequester,
                        buttonModifier = Modifier.focusLoop(previous = cancelFocusRequester, next = discardFocusRequester),
                    ) {
                        ButtonText(saveLabel ?: stringResource(Res.string.save))
                    }
                    // Discarding loses the changes: a secondary destructive action, red and outlined.
                    FocusedOutlinedButton(
                        enabled = !isSaving,
                        onClick = {
                            choose(TelemetryDialogChoice.DISCARD)
                            onDiscard()
                        },
                        focusRequester = discardFocusRequester,
                        buttonModifier = Modifier.focusLoop(previous = saveFocusRequester, next = cancelFocusRequester),
                        colors = MtsButtons.destructiveOutlinedColors(),
                        border = MtsButtons.destructiveBorder(!isSaving),
                    ) {
                        ButtonText(stringResource(Res.string.discard))
                    }
                    FocusedTextButton(
                        enabled = !isSaving,
                        onClick = {
                            choose(TelemetryDialogChoice.CANCEL)
                            onCancel()
                        },
                        focusRequester = cancelFocusRequester,
                        buttonModifier = Modifier.focusLoop(previous = discardFocusRequester, next = saveFocusRequester),
                    ) {
                        ButtonText(stringResource(Res.string.cancel))
                    }
                }
            },
        )
    }
}

@Preview(device = Devices.DESKTOP)
@Composable
private fun UnsavedChangesDialogPreview() {
    MtsTheme(useDarkTheme = false, adminApp = true) {
        UnsavedChangesDialog(
            isSaving = false,
            onSave = {},
            onDiscard = {},
            onCancel = {},
        )
    }
}
