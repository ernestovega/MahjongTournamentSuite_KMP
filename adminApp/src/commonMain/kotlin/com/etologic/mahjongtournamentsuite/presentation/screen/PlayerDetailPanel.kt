package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistration
import com.etologic.mahjongtournamentsuite.domain.model.DEFAULT_REGISTRATION_CURRENCY
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtra
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraType
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtras
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.displayName
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.LARGE_TEXT_SCALE
import com.etologic.mahjongtournamentsuite.presentation.components.MtsButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardDefaults
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCheckboxRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDivider
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.ScrollableColumnWithScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.extraAnswerText
import com.etologic.mahjongtournamentsuite.presentation.components.label
import com.etologic.mahjongtournamentsuite.presentation.navigation.opensInNewTab
import com.etologic.mahjongtournamentsuite.presentation.navigation.screenRoute
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasizedIf
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.theme.roomForText
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.rememberTemplate
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.account_has
import mahjongtournamentsuite.adminapp.generated.resources.assign
import mahjongtournamentsuite.adminapp.generated.resources.clear
import mahjongtournamentsuite.adminapp.generated.resources.close
import mahjongtournamentsuite.adminapp.generated.resources.edit_account
import mahjongtournamentsuite.adminapp.generated.resources.edit_email
import mahjongtournamentsuite.adminapp.generated.resources.no
import mahjongtournamentsuite.adminapp.generated.resources.not_assigned
import mahjongtournamentsuite.adminapp.generated.resources.player_detail_change_player
import mahjongtournamentsuite.adminapp.generated.resources.player_detail_edit_team
import mahjongtournamentsuite.adminapp.generated.resources.player_detail_no_email
import mahjongtournamentsuite.adminapp.generated.resources.player_detail_registration
import mahjongtournamentsuite.adminapp.generated.resources.player_detail_tables
import mahjongtournamentsuite.adminapp.generated.resources.player_detail_with_team
import mahjongtournamentsuite.adminapp.generated.resources.player_n
import mahjongtournamentsuite.adminapp.generated.resources.players_not_paid
import mahjongtournamentsuite.adminapp.generated.resources.reg_food
import mahjongtournamentsuite.adminapp.generated.resources.reg_paid
import mahjongtournamentsuite.adminapp.generated.resources.round_control_not_started
import mahjongtournamentsuite.adminapp.generated.resources.round_control_table_in_play
import mahjongtournamentsuite.adminapp.generated.resources.send_invitation
import mahjongtournamentsuite.adminapp.generated.resources.send_reminder
import mahjongtournamentsuite.adminapp.generated.resources.substitute
import mahjongtournamentsuite.adminapp.generated.resources.substitution
import mahjongtournamentsuite.adminapp.generated.resources.table
import mahjongtournamentsuite.adminapp.generated.resources.table_done
import mahjongtournamentsuite.adminapp.generated.resources.team
import mahjongtournamentsuite.adminapp.generated.resources.yes
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedIconButton as IconButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedOutlinedButton as OutlinedButton

internal const val PlayerDetailTag = "player-detail"

/** What the details of one slot show, besides the slot: its player, the registration and the tables. */
internal data class PlayerDetailData(
    val slot: TournamentPlayer,
    val player: Player?,
    /** Null in a tournament without teams. */
    val teamName: String?,
    val teammates: List<String> = emptyList(),
    /** Null when the person has no registration. */
    val registration: AdminRegistration? = null,
    val extras: List<RegistrationExtra> = emptyList(),
    /** The currency of the registrations, for the mark of the payment. */
    val currency: String = DEFAULT_REGISTRATION_CURRENCY,
    val roundTables: List<PlayerRoundTable> = emptyList(),
    /** The round in play, marked among the tables. */
    val currentRound: Int? = null,
    /** The name and the country code of each other player of the tables, by slot. */
    val rivals: Map<Int, Pair<String, String>> = emptyMap(),
)

/** What the user can do from the details. A null action has no button. */
internal class PlayerDetailActions(
    val onAssign: () -> Unit,
    val onClear: (() -> Unit)? = null,
    val onEditEmail: (() -> Unit)? = null,
    val onEditAccount: (() -> Unit)? = null,
    val onSend: (() -> Unit)? = null,
    val onPaidChange: ((Boolean) -> Unit)? = null,
    val onEditTeam: (() -> Unit)? = null,
    val onSubstitute: (() -> Unit)? = null,
)

/**
 * The details of one tournament slot: its player, the account, the registration, the tables of every round, the team
 * and the substitution, each in its own card. The right panel of a wide screen, or the full screen of a phone.
 * [onClose] shows the X of the panel; the full screen has its own.
 */
@Composable
internal fun PlayerDetailContent(
    data: PlayerDetailData,
    actions: PlayerDetailActions,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
) {
    val slot = data.slot
    val player = data.player
    val playerLabel = rememberTemplate(Res.string.player_n)
    val state = slot.accountState()
    ScrollableColumnWithScrollbar(
        state = rememberScrollState(),
        modifier = modifier.fillMaxSize().testTag(PlayerDetailTag),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
    ) {
        // The photo, the name and what says who the player is.
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            TournamentPlayerPhoto(
                photoUrl = player?.publicPhotoUrl,
                playerName = player?.displayName.orEmpty(),
                columnWidth = DetailPhotoSize,
                size = DetailPhotoSize,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    playerLabel(slot.id).uppercase(),
                    style = MaterialTheme.typography.labelMedium.emphasized(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    player?.let { "${it.firstName.trim()} ${it.lastName.trim()}" } ?: stringResource(Res.string.not_assigned),
                    // The name in the text font, as in the list: the display font of the titles reads badly in a name.
                    style = MaterialTheme.typography.titleLarge.inTextFont().emphasized().holdingTitle(),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (player != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        CountryFlag(code = player.country, width = 20.dp)
                        Text(
                            // The flag already says the country: no name beside it (Ernesto, 2026-12-12).
                            "EMA ${player.emaId}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                // The account goes here, under who the player is, with no card of its own (Ernesto, 30-nov-2026).
                if (state != SlotAccountState.NOT_ASSIGNED) {
                    // The payment beside the account, when the tournament took registrations (Ernesto, 30-nov-2026).
                    // The payment goes under the account when both do not fit, so neither is cut with a big text (Ernesto, 2026-12-12).
                    FlowRow(
                        Modifier.padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AccountPill(state)
                        data.registration?.let { PaidPill(it.paid, data.currency) }
                    }
                    if (!slot.hasAccount || !slot.email.isNullOrBlank()) {
                        // The email that waits for the invitation, or the warning that there is none.
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                slot.email?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.player_detail_no_email),
                                style = MaterialTheme.typography.bodyMedium.emphasized(),
                                color = if (slot.hasEmail) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            actions.onEditEmail?.let {
                                IconButton(onClick = it, enabled = enabled) {
                                    Icon(Icons.Default.Edit, contentDescription = stringResource(Res.string.edit_email), modifier = Modifier.size(18.dp.withTextScale()))
                                }
                            }
                        }
                    }
                }
            }
            if (onClose != null) {
                // The drawn X sits as far from the corner as the photo: its right edge on the edge of the cards and its top on
                // the top of the photo (Ernesto, 30-nov-2026). The touch area keeps its size around it.
                IconButton(onClick = onClose, modifier = Modifier.align(Alignment.Top).offset(x = CloseGlyphInset, y = -CloseGlyphInset)) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.close))
                }
            }
        }
        // The buttons of the account on the left; the ones that change or clear the player on the right, in red, because
        // they undo the assignment: Clear filled (Ernesto, 30-nov-2026). They wrap to a new line when they do not fit.
        FlowRow2 {
            if (state != SlotAccountState.NOT_ASSIGNED) {
                actions.onSend?.let {
                    Button(onClick = it, enabled = enabled, contentPadding = DetailButtonPadding) {
                        ButtonText(stringResource(if (state == SlotAccountState.READY) Res.string.send_reminder else Res.string.send_invitation))
                    }
                }
                actions.onEditAccount?.let { OutlinedButton(onClick = it, enabled = enabled, modifier = Modifier.opensInNewTab(it.screenRoute)) { ButtonText(stringResource(Res.string.edit_account)) } }
            }
            val onSubstitute = actions.onSubstitute
            if (slot.isAssignedSlot() && onSubstitute != null) {
                // Once the tournament has started, a player is substituted instead of changed or cleared (Ernesto, 30-nov-2026).
                Spacer(Modifier.weight(1f))
                OutlinedButton(onClick = onSubstitute, enabled = enabled, contentPadding = DetailButtonPadding) {
                    ButtonText(stringResource(if (slot.substitution == null) Res.string.substitute else Res.string.substitution))
                }
            } else if (slot.isAssignedSlot()) {
                Spacer(Modifier.weight(1f))
                OutlinedButton(
                    onClick = actions.onAssign,
                    enabled = enabled,
                    colors = MtsButtons.destructiveOutlinedColors(),
                    border = MtsButtons.destructiveBorder(enabled),
                    contentPadding = DetailButtonPadding,
                ) { ButtonText(stringResource(Res.string.player_detail_change_player)) }
                actions.onClear?.let {
                    Button(
                        onClick = it,
                        enabled = enabled,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                        contentPadding = DetailButtonPadding,
                    ) { ButtonText(stringResource(Res.string.clear)) }
                }
            } else {
                Button(onClick = actions.onAssign, enabled = enabled) { ButtonText(stringResource(Res.string.assign)) }
            }
        }

        data.registration?.let { registration ->
            DetailCard(
                title = stringResource(Res.string.player_detail_registration),
            ) {
                // The box lines up with the answers below it: the name takes the same share of the line as theirs.
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val nameWidth = maxWidth * DetailNameShare
                    MtsCheckboxRow(
                        checked = registration.paid,
                        onCheckedChange = actions.onPaidChange,
                        enabled = enabled && actions.onPaidChange != null,
                        modifier = Modifier.fillMaxWidth(),
                        controlPadding = 0.dp,
                        boxLast = true,
                    ) {
                        Text(
                            stringResource(Res.string.reg_paid),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(nameWidth).padding(vertical = 8.dp),
                        )
                    }
                }
                RegistrationExtras.visible(data.extras, registration.extras).forEach { field ->
                    val answer = registration.extras[field.id]
                    val text = when {
                        answer == null || answer.isEmpty -> "—"
                        field.type == RegistrationExtraType.YES_NO ->
                            stringResource(if (RegistrationExtra.YES in answer.optionIds) Res.string.yes else Res.string.no)
                        else -> extraAnswerText(field, answer)
                    }
                    DetailLine(field.title) { DetailValue(text) }
                }
                if (registration.foodRestrictions.isNotBlank()) {
                    DetailLine(stringResource(Res.string.reg_food)) { DetailValue(registration.foodRestrictions) }
                }
            }
        }

        if (data.roundTables.isNotEmpty()) {
            DetailCard(title = stringResource(Res.string.player_detail_tables)) {
                Column(Modifier.fillMaxWidth()) {
                    data.roundTables.forEachIndexed { index, roundTable ->
                        if (index > 0) MtsDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        RoundHistoryLine(roundTable, now = roundTable.roundId == data.currentRound, rivals = data.rivals)
                    }
                }
            }
        }

        data.teamName?.let { teamName ->
            DetailCard(title = stringResource(Res.string.team)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TeamNumberBadge(slot.team)
                    Text(teamName, style = MaterialTheme.typography.bodyLarge.emphasized(), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (data.teammates.isNotEmpty()) {
                    Text(
                        stringResource(Res.string.player_detail_with_team, data.teammates.joinToString(", ")),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                actions.onEditTeam?.let { OutlinedButton(onClick = it, enabled = enabled) { ButtonText(stringResource(Res.string.player_detail_edit_team)) } }
            }
        }

        // The button is beside the player, at the top; the card only tells of a substitution that exists.
        slot.substitution?.let { substitution ->
            DetailCard(title = stringResource(Res.string.substitution)) {
                Text(
                    substitution.label(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun TournamentPlayer.isAssignedSlot() = assignedEmaId != null

private val DetailPhotoSize = 88.dp

/**
 * One round of a player: the round, the table, the wind of the seat, the other three players of the table and how far
 * the table has gone. The round in play stands out.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoundHistoryLine(roundTable: PlayerRoundTable, now: Boolean, rivals: Map<Int, Pair<String, String>>) {
    val colors = MaterialTheme.colorScheme
    val pending = !now && roundTable.state == RoundTableState.PENDING
    // The round in play is a green line with every text in white, and its table chip stays white (Ernesto, 30-nov-2026).
    val textColor = if (now) colors.onPrimary else colors.onSurfaceVariant
    val bigLetters = LocalDensity.current.fontScale >= LARGE_TEXT_SCALE
    val state: @Composable () -> Unit = {
        Text(
            stringResource(
                when {
                    now || roundTable.state == RoundTableState.IN_PLAY -> Res.string.round_control_table_in_play
                    roundTable.state == RoundTableState.DONE -> Res.string.table_done
                    else -> Res.string.round_control_not_started
                },
            ),
            style = MaterialTheme.typography.labelMedium.emphasizedIf(now),
            color = textColor,
            maxLines = 1,
        )
    }
    Column(
        Modifier
            .fillMaxWidth()
            .background(if (now) MtsTheme.colors.selection else Color.Transparent, MaterialTheme.shapes.small)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(PlayerRoundHistoryTag),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "R${roundTable.roundId}",
                style = MaterialTheme.typography.labelLarge.emphasized(),
                color = textColor,
                modifier = Modifier.widthIn(min = 32.dp.roomForText()),
                textAlign = TextAlign.Center,
            )
            RoundTableChip(
                caption = stringResource(Res.string.table).uppercase(),
                table = roundTable.tableId.toString(),
                now = now,
                pending = pending,
                onSelection = true,
                modifier = Modifier.widthIn(min = 56.dp.roomForText()).heightIn(min = 40.dp.roomForText()),
            )
            if (bigLetters) {
                Spacer(Modifier.weight(1f))
            } else {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    roundTable.rivalIds.forEach { id ->
                        val (name, country) = rivals[id] ?: (stringResource(Res.string.player_n, id) to "")
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            CountryFlag(code = country, width = 16.dp, tooltip = false)
                            Text(name, style = MaterialTheme.typography.bodySmall, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            state()
        }
        if (bigLetters) {
            // With big letters the rivals go under the line, one per line: between the chip and the state the names had no
            // room and only their flags showed (UX review 12-dic-2026).
            roundTable.rivalIds.forEach { id ->
                val (name, country) = rivals[id] ?: (stringResource(Res.string.player_n, id) to "")
                Row(
                    Modifier.padding(start = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CountryFlag(code = country, width = 16.dp.withTextScale(), tooltip = false)
                    NameText(name, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodySmall, color = textColor, emphasized = false)
                }
            }
        }
    }
}

// Narrower buttons, so Remind, Change player and Clear fit on one line of the details.
private val DetailButtonPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)

// The name of a detail line takes this share of the line and its value the rest.
private const val DetailNameWeight = 1f
private const val DetailValueWeight = 1.4f
private const val DetailNameShare = DetailNameWeight / (DetailNameWeight + DetailValueWeight)

// The Close icon draws its X 5 dp inside its 24 dp box, in a 48 dp touch area: 12 + 5 dp from the edge of the button.
private val CloseGlyphInset = 17.dp

internal const val PlayerRoundHistoryTag = "playerRoundHistory"

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRow2(spacing: Dp = 8.dp, content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalArrangement = Arrangement.spacedBy(spacing),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

/** One card of the details, with its title and an optional mark at the end of the title. */
@Composable
private fun DetailCard(
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    MtsCard(Modifier.fillMaxWidth(), style = MtsCardStyle.Inset, border = MtsCardDefaults.outlinedBorder()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleSmall.emphasized(), modifier = Modifier.weight(1f))
                trailing?.invoke()
            }
            content()
        }
    }
}

/** A name at the start and its value at the end, with a thin line above. */
@Composable
private fun DetailLine(name: String, value: @Composable () -> Unit) {
    Column {
        // The gap of the card and the row above sit over the line: xs + xxs more under it keeps it in the middle
        // (Ernesto, 14-dic-2026: always symmetric).
        MtsDivider(
            Modifier.padding(bottom = MtsTheme.spacing.xs + MtsTheme.spacing.xxs),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        )
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(DetailNameWeight).padding(end = 12.dp))
            Box(Modifier.weight(DetailValueWeight, fill = false), contentAlignment = Alignment.CenterEnd) { value() }
        }
    }
}

@Composable
private fun DetailValue(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium.emphasized(), textAlign = TextAlign.End)
}

/** The state of the account in a small pill with its icon. */
@Composable
internal fun AccountPill(state: SlotAccountState) {
    Pill(
        icon = { Icon(state.icon(), contentDescription = null, tint = state.tint(), modifier = Modifier.size(16.dp.withTextScale())) },
        text = stringResource(if (state == SlotAccountState.READY) Res.string.account_has else state.label()),
    )
}

@Composable
private fun PaidPill(paid: Boolean, currency: String) {
    // Like the account: the mark in its color, the text in the color of the text (Ernesto, 30-nov-2026).
    Pill(
        icon = { CurrencyMark(currency = currency, paid = paid, size = 16.dp) },
        text = stringResource(if (paid) Res.string.reg_paid else Res.string.players_not_paid),
    )
}

@Composable
private fun Pill(icon: (@Composable () -> Unit)?, text: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Surface(shape = MtsTheme.shapes.pill, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon?.invoke()
            Text(text, style = MaterialTheme.typography.labelMedium.emphasized(), color = color, maxLines = 1)
        }
    }
}
