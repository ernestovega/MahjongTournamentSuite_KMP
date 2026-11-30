package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.etologic.mahjongtournamentsuite.domain.model.currencySymbol
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.DialogBackHandler
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsFilterChip
import com.etologic.mahjongtournamentsuite.presentation.components.ScrollableColumnWithScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.horizontalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.cancel
import mahjongtournamentsuite.adminapp.generated.resources.edit_team_n
import mahjongtournamentsuite.adminapp.generated.resources.players_clear_selection
import mahjongtournamentsuite.adminapp.generated.resources.players_mark_paid
import mahjongtournamentsuite.adminapp.generated.resources.players_send_confirm
import mahjongtournamentsuite.adminapp.generated.resources.players_send_invitations
import mahjongtournamentsuite.adminapp.generated.resources.players_send_need_email
import mahjongtournamentsuite.adminapp.generated.resources.players_send_reminders
import mahjongtournamentsuite.adminapp.generated.resources.players_send_skipped
import mahjongtournamentsuite.adminapp.generated.resources.players_send_title
import mahjongtournamentsuite.adminapp.generated.resources.round
import mahjongtournamentsuite.adminapp.generated.resources.round_control_table_in_play
import mahjongtournamentsuite.adminapp.generated.resources.round_n
import mahjongtournamentsuite.adminapp.generated.resources.selected_count
import mahjongtournamentsuite.adminapp.generated.resources.send_invitation
import mahjongtournamentsuite.adminapp.generated.resources.send_reminder
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedTextButton as TextButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedIconButton as IconButton

internal const val PlayersSelectionBarTag = "players-selection-bar"

/**
 * The bar that replaces nothing and floats over the bottom of the list while some players are selected: how many,
 * the invitations and the reminders they can get, and Mark as paid when the tournament had registrations.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlayersSelectionBar(
    selectedCount: Int,
    plan: SendPlan,
    busy: Boolean,
    onInvite: () -> Unit,
    onRemind: () -> Unit,
    onMarkPaid: (() -> Unit)?,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        shadowElevation = 6.dp,
        modifier = modifier.testTag(PlayersSelectionBarTag),
    ) {
        FlowRow(
            Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.selected_count, selectedCount),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(end = 8.dp),
            )
            Button(onClick = onInvite, enabled = !busy && plan.invitationCount > 0) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                ButtonText("${stringResource(Res.string.send_invitation)} (${plan.invitationCount})", Modifier.padding(start = 8.dp))
            }
            Button(onClick = onRemind, enabled = !busy && plan.reminders.isNotEmpty()) {
                Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                ButtonText("${stringResource(Res.string.send_reminder)} (${plan.reminders.size})", Modifier.padding(start = 8.dp))
            }
            onMarkPaid?.let {
                TextButton(
                    onClick = it,
                    enabled = !busy,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.inversePrimary),
                ) { ButtonText(stringResource(Res.string.players_mark_paid)) }
            }
            IconButton(onClick = onClear) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.players_clear_selection))
            }
        }
    }
}

/** Asks before the emails go out: how many invitations, how many reminders, and how many need an email typed first. */
@Composable
internal fun PlayersSendConfirmDialog(
    plan: SendPlan,
    busy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val total = plan.total
    TrackedDialog("PlayersSendConfirm") {
        AlertDialog(
            modifier = Modifier.appFocusGroup(),
            onDismissRequest = { if (!busy) onDismiss() },
            title = { MtsDialogTitle(stringResource(Res.string.players_send_title)) },
            text = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (plan.invitations.isNotEmpty()) {
                        SendLine(Icons.Filled.PersonAdd, stringResource(Res.string.players_send_invitations), plan.invitations.size)
                    }
                    if (plan.reminders.isNotEmpty()) {
                        SendLine(Icons.Filled.Email, stringResource(Res.string.players_send_reminders), plan.reminders.size)
                    }
                    if (plan.needEmail.isNotEmpty()) {
                        SendLine(Icons.Filled.Edit, stringResource(Res.string.players_send_need_email), plan.needEmail.size)
                    }
                    if (plan.skipped.isNotEmpty()) {
                        SendLine(Icons.Filled.WarningAmber, stringResource(Res.string.players_send_skipped), plan.skipped.size, error = true)
                    }
                }
            },
            confirmButton = {
                MtsDialogButtons {
                    Button(enabled = !busy && total > 0, onClick = onConfirm) { ButtonText(stringResource(Res.string.players_send_confirm, total)) }
                    TextButton(enabled = !busy, onClick = onDismiss) { ButtonText(stringResource(Res.string.cancel)) }
                }
            },
        )
    }
}

@Composable
private fun SendLine(icon: ImageVector, text: String, count: Int, error: Boolean = false) {
    val color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Text(text, color = color, modifier = Modifier.weight(1f))
        Text(count.toString(), color = color, fontWeight = FontWeight.Bold)
    }
}

/**
 * The header of a group of the list: the number and the name of a team, with its EDIT, or the flag and the name of a
 * country. The count of its players at the end.
 */
@Composable
internal fun PlayersGroupHeader(
    group: PlayersGroup,
    title: String,
    count: Int,
    onEditTeam: (() -> Unit)?,
    modifier: Modifier = Modifier,
    /** How far the table has gone, at the end of the header of a table. */
    status: String? = null,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(start = 16.dp, end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                group.teamId?.let { TeamNumberBadge(it) }
                group.tableId?.takeIf { it > 0 }?.let { TeamNumberBadge(it) }
                group.country?.let { CountryFlag(code = it, width = 22.dp, tooltip = false) }
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(count.toString(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            status?.let {
                Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, modifier = Modifier.padding(end = 8.dp))
            }
            if (onEditTeam != null && group.teamId != null) {
                IconButton(onClick = onEditTeam) {
                    Icon(Icons.Filled.Edit, contentDescription = stringResource(Res.string.edit_team_n, group.teamId), modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

/**
 * The round whose tables the groups by table show: the title and one item per round side by side, the chosen one
 * filled. The round in play has a dot. With many rounds the items scroll sideways.
 */
@Composable
internal fun TablesRoundSelector(
    round: Int,
    rounds: List<Int>,
    inPlayRound: Int?,
    onRoundChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    Row(modifier.testTag(TablesRoundStepperTag), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(Res.string.round),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Row(Modifier.horizontalScrollWithIndicators(scrollState), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            rounds.forEach { item ->
                val selected = item == round
                val description = stringResource(Res.string.round_n, item) +
                    if (item == inPlayRound) " · " + stringResource(Res.string.round_control_table_in_play) else ""
                MtsFilterChip(
                    selected = selected,
                    onClick = { onRoundChange(item) },
                    label = { Text(item.toString(), fontWeight = FontWeight.Bold) },
                    leadingIcon = if (item == inPlayRound) {
                        {
                            Box(
                                Modifier
                                    .size(8.dp)
                                    .background(if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary, CircleShape),
                            )
                        }
                    } else {
                        null
                    },
                    modifier = Modifier.semantics { contentDescription = description },
                )
            }
        }
    }
}

internal const val TablesRoundStepperTag = "tablesRoundStepper"

/** The mark of a player who has not paid, at the end of its row. */
@Composable
internal fun NotPaidMark(description: String, currency: String) {
    CurrencyMark(currency = currency, paid = false, size = 20.dp, modifier = Modifier.semantics { contentDescription = description })
}

/**
 * The symbol of the currency of the tournament (€ by default): green when paid, red and crossed out when not
 * (Ernesto, 30-nov-2026).
 */
@Composable
internal fun CurrencyMark(currency: String, paid: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val color = if (paid) MtsTheme.colors.scoreOk else notPaidColor()
    val symbol = currencySymbol(currency)
    Box(
        modifier
            .size(size)
            .drawWithContent {
                drawContent()
                if (!paid) {
                    val inset = this.size.minDimension * 0.12f
                    drawLine(color, Offset(inset, inset), Offset(this.size.width - inset, this.size.height - inset), strokeWidth = this.size.minDimension * 0.1f)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            symbol,
            color = color,
            fontWeight = FontWeight.Bold,
            fontSize = with(LocalDensity.current) { (size * if (symbol.length > 1) 0.42f else 0.8f).toSp() },
            lineHeight = with(LocalDensity.current) { size.toSp() },
            maxLines = 1,
        )
    }
}

/**
 * A screen over the whole window of a phone, with the purple bar of the app, its back arrow and [title]: the filters
 * and the details of a player. [bottomBar] stays under the content, such as "Show 12 players".
 */
@Composable
internal fun PlayersFullPage(
    name: String,
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    actions: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    scrolls: Boolean = true,
    content: @Composable () -> Unit,
) {
    TrackedDialog(name) {
        // The back of the browser closes it on the web, as the arrow of the bar does.
        DialogBackHandler(onDismiss = onBack)
        Dialog(onDismissRequest = onBack, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                AppScaffold(title = title, subtitle = subtitle, onBack = onBack, actions = actions, autoFocusFirst = false) {
                    Column(Modifier.fillMaxSize()) {
                        if (scrolls) {
                            ScrollableColumnWithScrollbar(state = rememberScrollState(), modifier = Modifier.weight(1f).fillMaxWidth()) { content() }
                        } else {
                            Box(Modifier.weight(1f).fillMaxWidth()) { content() }
                        }
                        bottomBar?.let {
                            Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                                Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { it() }
                            }
                        }
                    }
                }
            }
        }
    }
}
