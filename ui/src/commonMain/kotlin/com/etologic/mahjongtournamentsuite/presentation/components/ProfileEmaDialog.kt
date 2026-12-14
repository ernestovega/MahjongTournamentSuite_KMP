package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.UserProfile
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.asString
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.launch
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.action_cancel
import mahjongtournamentsuite.ui.generated.resources.dropdown_search
import mahjongtournamentsuite.ui.generated.resources.profile_ema_change
import mahjongtournamentsuite.ui.generated.resources.profile_ema_change_info
import mahjongtournamentsuite.ui.generated.resources.profile_ema_current
import mahjongtournamentsuite.ui.generated.resources.profile_ema_no_matches
import mahjongtournamentsuite.ui.generated.resources.profile_ema_number
import mahjongtournamentsuite.ui.generated.resources.profile_ema_used_by
import org.jetbrains.compose.resources.stringResource

/**
 * Lets a super admin change the own EMA number from the profile (Ernesto, 2026-12-14). Everybody else sees it only.
 * [loadPlayers] gives the EMA players to search. [loadOwners] gives, for each EMA number that another account owns,
 * who owns it: those players show greyed out and cannot be picked. [save] sets the picked number.
 */
class ProfileEmaEditor(
    val loadPlayers: suspend () -> List<Player>,
    val loadOwners: suspend () -> Map<String, String> = { emptyMap() },
    val save: suspend (emaId: String) -> AppResult<UserProfile>,
)

/** The pencil beside the EMA number of the profile, which opens [ProfileEmaDialog]. */
const val PROFILE_EMA_CHANGE_TAG = "profile-ema-change"

/** The search of [ProfileEmaDialog]. */
const val PROFILE_EMA_SEARCH_TAG = "profile-ema-search"

/**
 * The dialog that changes the own EMA number: the same EMA search as every other EMA field. A pick saves it at once and
 * closes the dialog. [current] is the number of the account now, which shows greyed out.
 */
@Composable
fun ProfileEmaDialog(
    editor: ProfileEmaEditor,
    current: String?,
    onSaved: (UserProfile) -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var players by remember { mutableStateOf<List<Player>?>(null) }
    var owners by remember { mutableStateOf(emptyMap<String, String>()) }
    var query by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<UiText?>(null) }
    val searchFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        // Without the owners the search still works: the server refuses a number of another account all the same.
        owners = runCatching { editor.loadOwners() }.getOrDefault(emptyMap())
        players = runCatching { editor.loadPlayers() }.getOrDefault(emptyList())
    }
    LaunchedEffect(players) { if (players != null) runCatching { searchFocus.requestFocus() } }
    val usedByMe = stringResource(Res.string.profile_ema_current)

    fun pick(player: Player) {
        if (saving) return
        saving = true
        error = null
        scope.launch {
            when (val result = editor.save(player.emaId)) {
                is AppResult.Success -> {
                    onSaved(result.value)
                    onDismiss()
                }
                is AppResult.Failure -> error = result.error.toUiText()
            }
            saving = false
        }
    }

    TrackedDialog("ProfileEma") {
        AlertDialog(
            onDismissRequest = { if (!saving) onDismiss() },
            modifier = Modifier.appFocusGroup(),
            title = { MtsDialogTitle(stringResource(Res.string.profile_ema_change)) },
            text = {
                Column(Modifier.fillMaxWidth().dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MtsDialogText(stringResource(Res.string.profile_ema_change_info))
                    val loaded = players
                    if (loaded == null) {
                        AppLoadingCompact()
                    } else {
                        if (saving) LinearProgressIndicator(Modifier.fillMaxWidth())
                        EmaPlayerSearchField(
                            query = query,
                            onQueryChange = {
                                query = it
                                error = null
                            },
                            players = loaded,
                            onPick = ::pick,
                            noMatchesText = stringResource(Res.string.profile_ema_no_matches),
                            label = stringResource(Res.string.profile_ema_number),
                            placeholder = stringResource(Res.string.dropdown_search),
                            enabled = !saving,
                            focusRequester = searchFocus,
                            fieldTag = PROFILE_EMA_SEARCH_TAG,
                            unavailableReason = { player ->
                                when {
                                    player.emaId == current -> usedByMe
                                    else -> owners[player.emaId]?.let { stringResource(Res.string.profile_ema_used_by, it) }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    error?.let {
                        Text(it.asString(), Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    }
                    MtsDialogScrollButtons {
                        FocusedTextButton(onClick = onDismiss, enabled = !saving) { ButtonText(stringResource(Res.string.action_cancel)) }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}
