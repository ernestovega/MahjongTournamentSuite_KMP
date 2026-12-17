package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.runtime.Composable
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.update_available_download
import mahjongtournamentsuite.ui.generated.resources.update_available_message
import mahjongtournamentsuite.ui.generated.resources.update_available_title
import org.jetbrains.compose.resources.stringResource

/**
 * Tells the user of the desktop app that [version] is out. [onDownload] opens its download page; the cross of the title
 * ([onDismiss]) closes the dialog until the next start, with no "Later" button (Ernesto, 2026-12-17). See
 * docs/desktop-release.md.
 */
@Composable
fun UpdateAvailableDialog(version: String, onDownload: () -> Unit, onDismiss: () -> Unit) {
    TrackedDialog("UpdateAvailable") {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { ClosableDialogTitle(stringResource(Res.string.update_available_title), onClose = onDismiss) },
            text = { MtsDialogText(stringResource(Res.string.update_available_message, version)) },
            confirmButton = {
                MtsDialogButtons {
                    DebouncedButton(onClick = onDownload) { ButtonText(stringResource(Res.string.update_available_download)) }
                }
            },
        )
    }
}
