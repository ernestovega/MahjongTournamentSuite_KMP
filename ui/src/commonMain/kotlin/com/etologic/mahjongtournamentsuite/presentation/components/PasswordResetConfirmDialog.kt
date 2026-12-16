package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.password_reset_confirm
import mahjongtournamentsuite.ui.generated.resources.password_reset_invalid_email
import mahjongtournamentsuite.ui.generated.resources.password_reset_message
import mahjongtournamentsuite.ui.generated.resources.password_reset_title
import mahjongtournamentsuite.ui.generated.resources.sign_in_enter_email
import mahjongtournamentsuite.ui.generated.resources.sign_in_reset_sent
import org.jetbrains.compose.resources.stringResource

/**
 * Shows the email that gets the password reset link before it is sent: the link goes to the email typed in the sign-in
 * form, which is not obvious. [onConfirm] sends it. [onDismiss] closes the dialog so the email can be corrected.
 */
@Composable
fun PasswordResetConfirmDialog(email: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    TrackedDialog("PasswordResetConfirm") {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { ClosableDialogTitle(stringResource(Res.string.password_reset_title), onClose = onDismiss) },
            text = { MtsDialogText(stringResource(Res.string.password_reset_message, email)) },
            confirmButton = {
                MtsDialogButtons {
                    DebouncedButton(onClick = onConfirm) { ButtonText(stringResource(Res.string.password_reset_confirm)) }
                }
            },
        )
    }
}

private val EMAIL_FORMAT = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

/**
 * The error to show when [email] cannot be an email, or null. A well formed email never gets an error: whether an
 * account exists, the answer is the same.
 */
fun passwordResetEmailError(email: String): UiText? = if (EMAIL_FORMAT.matches(email.trim())) null else UiText.of(Res.string.password_reset_invalid_email)

/**
 * The "Forgot password" of the sign-in form of both apps. The returned function checks the [email] (focusing
 * [emailRequester] when it is empty or malformed), then asks to confirm it in [PasswordResetConfirmDialog], and [send]
 * sends the link. A well formed email never gets an error, so nobody learns which emails have an account: only a lost
 * connection is told. [onError], [onInfo] and [onBusy] show the outcome in the form.
 */
@Composable
fun rememberPasswordReset(
    email: String,
    emailRequester: FocusRequester,
    onError: (UiText?) -> Unit,
    onInfo: (UiText?) -> Unit,
    onBusy: (Boolean) -> Unit,
    send: suspend (String) -> AppResult<*>,
): () -> Unit {
    var confirming by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    if (confirming) {
        PasswordResetConfirmDialog(
            email = email.trim(),
            onConfirm = {
                confirming = false
                onBusy(true)
                scope.launch {
                    val result = send(email.trim())
                    // In the UI tests the coroutine can come back on a worker thread: the form changes on the main one.
                    withContext(Dispatchers.Main) {
                        if (result is AppResult.Failure && result.error == AppError.Network) {
                            onError(result.error.toUiText())
                        } else {
                            onInfo(UiText.of(Res.string.sign_in_reset_sent))
                        }
                        onBusy(false)
                    }
                }
            },
            onDismiss = {
                confirming = false
                emailRequester.requestFocus()
            },
        )
    }
    return {
        onError(null)
        onInfo(null)
        val problem = if (email.trim().isEmpty()) UiText.of(Res.string.sign_in_enter_email) else passwordResetEmailError(email)
        if (problem != null) {
            onError(problem)
            emailRequester.requestFocus()
        } else {
            confirming = true
        }
    }
}
