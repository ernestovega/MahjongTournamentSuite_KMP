package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.PlayerCountBlocker
import com.etologic.mahjongtournamentsuite.domain.model.PlayerCountOutcome
import com.etologic.mahjongtournamentsuite.domain.model.PlayerCountRules
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.presentation.components.AdminSearchField
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.AppTooltipBox
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.DrawBackupRunningNote
import com.etologic.mahjongtournamentsuite.presentation.components.DrawExplanationButton
import com.etologic.mahjongtournamentsuite.presentation.components.DrawExplanationDialog
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedIconButton
import com.etologic.mahjongtournamentsuite.presentation.components.InfoNotice
import com.etologic.mahjongtournamentsuite.presentation.components.InfoTip
import com.etologic.mahjongtournamentsuite.presentation.components.LARGE_TEXT_SCALE
import com.etologic.mahjongtournamentsuite.presentation.components.LazyColumnWithScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.ListItemMotion
import com.etologic.mahjongtournamentsuite.presentation.components.LoadMissingSession
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.MtsButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCheckboxRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDivider
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDropdownMenu
import com.etologic.mahjongtournamentsuite.presentation.components.MtsRadioRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSwitchRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsTitledDivider
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.PlatformBackHandler
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn
import com.etologic.mahjongtournamentsuite.presentation.components.ScrollableColumnWithScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.TextWithInfo
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.screenFullBleed
import com.etologic.mahjongtournamentsuite.presentation.components.screenListPadding
import com.etologic.mahjongtournamentsuite.presentation.presenter.PlayerCountData
import com.etologic.mahjongtournamentsuite.presentation.presenter.PlayerCountDuring
import com.etologic.mahjongtournamentsuite.presentation.presenter.PlayerCountPresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.PlayerCountSlot
import com.etologic.mahjongtournamentsuite.presentation.presenter.PlayerCountWaiting
import com.etologic.mahjongtournamentsuite.presentation.store.AppMemoryStore
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.bigLetters
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasizedIf
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.matchesSearch
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.cancel
import mahjongtournamentsuite.adminapp.generated.resources.close
import mahjongtournamentsuite.adminapp.generated.resources.pc_add_locked
import mahjongtournamentsuite.adminapp.generated.resources.pc_add_table
import mahjongtournamentsuite.adminapp.generated.resources.pc_added_label
import mahjongtournamentsuite.adminapp.generated.resources.pc_added_slots
import mahjongtournamentsuite.adminapp.generated.resources.pc_added_tables
import mahjongtournamentsuite.adminapp.generated.resources.pc_added_teams
import mahjongtournamentsuite.adminapp.generated.resources.pc_added_waiting
import mahjongtournamentsuite.adminapp.generated.resources.pc_after
import mahjongtournamentsuite.adminapp.generated.resources.pc_back
import mahjongtournamentsuite.adminapp.generated.resources.pc_come_title
import mahjongtournamentsuite.adminapp.generated.resources.pc_confirm
import mahjongtournamentsuite.adminapp.generated.resources.pc_confirm_title
import mahjongtournamentsuite.adminapp.generated.resources.pc_continue
import mahjongtournamentsuite.adminapp.generated.resources.pc_done_extra_meetings
import mahjongtournamentsuite.adminapp.generated.resources.pc_done_tell_room
import mahjongtournamentsuite.adminapp.generated.resources.pc_done_text
import mahjongtournamentsuite.adminapp.generated.resources.pc_done_text_during
import mahjongtournamentsuite.adminapp.generated.resources.pc_done_title
import mahjongtournamentsuite.adminapp.generated.resources.pc_drawn_again_label
import mahjongtournamentsuite.adminapp.generated.resources.pc_drawn_again_rounds
import mahjongtournamentsuite.adminapp.generated.resources.pc_during_notice
import mahjongtournamentsuite.adminapp.generated.resources.pc_emails_failed
import mahjongtournamentsuite.adminapp.generated.resources.pc_emails_none
import mahjongtournamentsuite.adminapp.generated.resources.pc_emails_send
import mahjongtournamentsuite.adminapp.generated.resources.pc_emails_sent
import mahjongtournamentsuite.adminapp.generated.resources.pc_emails_skip
import mahjongtournamentsuite.adminapp.generated.resources.pc_emails_title
import mahjongtournamentsuite.adminapp.generated.resources.pc_empty_slot
import mahjongtournamentsuite.adminapp.generated.resources.pc_from_to
import mahjongtournamentsuite.adminapp.generated.resources.pc_info
import mahjongtournamentsuite.adminapp.generated.resources.pc_info_during
import mahjongtournamentsuite.adminapp.generated.resources.pc_kept_label
import mahjongtournamentsuite.adminapp.generated.resources.pc_kept_people
import mahjongtournamentsuite.adminapp.generated.resources.pc_kept_people_during
import mahjongtournamentsuite.adminapp.generated.resources.pc_kept_played_rounds
import mahjongtournamentsuite.adminapp.generated.resources.pc_kept_rounds
import mahjongtournamentsuite.adminapp.generated.resources.pc_kept_teams
import mahjongtournamentsuite.adminapp.generated.resources.pc_leave_label
import mahjongtournamentsuite.adminapp.generated.resources.pc_leave_people
import mahjongtournamentsuite.adminapp.generated.resources.pc_leave_people_teams
import mahjongtournamentsuite.adminapp.generated.resources.pc_leave_struck
import mahjongtournamentsuite.adminapp.generated.resources.pc_less_disabled
import mahjongtournamentsuite.adminapp.generated.resources.pc_locked_completed
import mahjongtournamentsuite.adminapp.generated.resources.pc_locked_no_rounds_left
import mahjongtournamentsuite.adminapp.generated.resources.pc_locked_pending
import mahjongtournamentsuite.adminapp.generated.resources.pc_locked_title
import mahjongtournamentsuite.adminapp.generated.resources.pc_marked_fits
import mahjongtournamentsuite.adminapp.generated.resources.pc_marked_less
import mahjongtournamentsuite.adminapp.generated.resources.pc_marked_more_or_less
import mahjongtournamentsuite.adminapp.generated.resources.pc_marked_none
import mahjongtournamentsuite.adminapp.generated.resources.pc_minimum
import mahjongtournamentsuite.adminapp.generated.resources.pc_new_slots
import mahjongtournamentsuite.adminapp.generated.resources.pc_new_teams
import mahjongtournamentsuite.adminapp.generated.resources.pc_no_match
import mahjongtournamentsuite.adminapp.generated.resources.pc_note
import mahjongtournamentsuite.adminapp.generated.resources.pc_note_during
import mahjongtournamentsuite.adminapp.generated.resources.pc_now
import mahjongtournamentsuite.adminapp.generated.resources.pc_points_annul
import mahjongtournamentsuite.adminapp.generated.resources.pc_points_keep
import mahjongtournamentsuite.adminapp.generated.resources.pc_points_leave_title
import mahjongtournamentsuite.adminapp.generated.resources.pc_points_team_by_round
import mahjongtournamentsuite.adminapp.generated.resources.pc_points_team_new
import mahjongtournamentsuite.adminapp.generated.resources.pc_points_team_title
import mahjongtournamentsuite.adminapp.generated.resources.pc_remove_locked
import mahjongtournamentsuite.adminapp.generated.resources.pc_remove_table
import mahjongtournamentsuite.adminapp.generated.resources.pc_removed_label
import mahjongtournamentsuite.adminapp.generated.resources.pc_removed_people
import mahjongtournamentsuite.adminapp.generated.resources.pc_removed_registrations
import mahjongtournamentsuite.adminapp.generated.resources.pc_removed_tables
import mahjongtournamentsuite.adminapp.generated.resources.pc_round_one
import mahjongtournamentsuite.adminapp.generated.resources.pc_rounds_span
import mahjongtournamentsuite.adminapp.generated.resources.pc_saving
import mahjongtournamentsuite.adminapp.generated.resources.pc_step_choose
import mahjongtournamentsuite.adminapp.generated.resources.pc_step_choose_during
import mahjongtournamentsuite.adminapp.generated.resources.pc_step_done
import mahjongtournamentsuite.adminapp.generated.resources.pc_step_review
import mahjongtournamentsuite.adminapp.generated.resources.pc_step_teams
import mahjongtournamentsuite.adminapp.generated.resources.pc_sure_text
import mahjongtournamentsuite.adminapp.generated.resources.pc_sure_text_during
import mahjongtournamentsuite.adminapp.generated.resources.pc_team_changes
import mahjongtournamentsuite.adminapp.generated.resources.pc_team_count
import mahjongtournamentsuite.adminapp.generated.resources.pc_teams_all
import mahjongtournamentsuite.adminapp.generated.resources.pc_teams_all_info
import mahjongtournamentsuite.adminapp.generated.resources.pc_teams_complete
import mahjongtournamentsuite.adminapp.generated.resources.pc_teams_incomplete
import mahjongtournamentsuite.adminapp.generated.resources.pc_teams_propose
import mahjongtournamentsuite.adminapp.generated.resources.pc_teams_propose_info
import mahjongtournamentsuite.adminapp.generated.resources.pc_teams_reset
import mahjongtournamentsuite.adminapp.generated.resources.pc_teams_title
import mahjongtournamentsuite.adminapp.generated.resources.pc_top_bar
import mahjongtournamentsuite.adminapp.generated.resources.pc_waiting_none
import mahjongtournamentsuite.adminapp.generated.resources.pc_waiting_title
import mahjongtournamentsuite.adminapp.generated.resources.reg_draw_calculating
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedOutlinedButton as OutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton as TextButton

/**
 * The change of the number of players of a tournament (docs/player-count-change.md), on its own screen, opened from
 * Players and from Edit tournament > Data. The organizer marks who leaves, or adds tables, reviews what the new draw
 * deletes and keeps, and sees the result with the emails sent. During the tournament people only leave: they stay in
 * the rankings struck through, and the rounds left are drawn again. The screen reads the tables to know which rounds
 * already have data, so [started] only says what the screen that opens it knew.
 */
@Composable
fun PlayerCountScreen(
    tournamentId: String,
    started: Boolean = false,
    onBack: () -> Unit,
) {
    val presenter = koinInject<PlayerCountPresenter>()
    val store = koinInject<AppMemoryStore>()
    LoadMissingSession()
    val tournaments by store.tournaments.collectAsState()
    val stored = tournaments.firstOrNull { it.id == tournamentId }
    val scope = rememberCoroutineScope()
    var data by remember(tournamentId) { mutableStateOf<PlayerCountData?>(null) }
    var error by remember { mutableStateOf<UiText?>(null) }
    var form by rememberSaveable(tournamentId, stateSaver = PlayerCountForm.Saver) { mutableStateOf(PlayerCountForm()) }
    var reviewing by rememberSaveable(tournamentId) { mutableStateOf(false) }
    // With teams, the step to reorganize the teams that stay incomplete (Ernesto, 24-nov).
    var teaming by rememberSaveable(tournamentId) { mutableStateOf(false) }
    var sure by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    var tries by remember { mutableStateOf<Long?>(null) }
    var backup by remember { mutableStateOf(false) }
    // The tournament before the change: the store has the new one once it is saved.
    var before by remember { mutableStateOf<Tournament?>(null) }
    var result by remember { mutableStateOf<PlayerCountOutcome?>(null) }
    val tournament = before ?: stored
    // The rounds with data come with the tables: once every round has some, nothing is left to draw.
    val blocker = tournament?.takeIf { result == null }?.let { PlayerCountRules.blockerOf(it, data?.firstRoundToDraw ?: 1) }

    LaunchedEffect(tournamentId, tournament != null, blocker) {
        val loadable = tournament ?: return@LaunchedEffect
        if (blocker != null || data != null) return@LaunchedEffect
        when (val loaded = presenter.load(loadable)) {
            is AppResult.Success -> data = loaded.value
            is AppResult.Failure -> error = loaded.error.toUiText()
        }
    }
    // The draw runs in this screen: leaving it now would lose it.
    PlatformBackHandler(enabled = working) {}

    val loaded = data
    val withTeams = tournament != null && loaded != null && form.needsTeams(tournament, loaded)
    val review = if (withTeams) 2 else 1
    val step = when {
        tournament == null || blocker != null -> null
        result != null -> review + 1
        loaded == null -> null
        working || reviewing -> review
        teaming && withTeams -> 1
        else -> 0
    }
    PlayerCountFrame(
        subtitle = tournament?.name,
        shortSubtitle = tournament?.shortName,
        step = step,
        withTeams = withTeams,
        during = loaded?.duringTournament == true,
        isLoading = blocker == null && (tournament == null || loaded == null),
        onBack = if (working) null else onBack,
    ) {
        error?.let {
            AppErrorDialog(message = it, onDismiss = {
                error = null
                if (data == null) onBack()
            })
        }
        when {
            tournament == null -> Unit
            blocker != null -> LockedContent(blocker, onBack)
            result != null -> {
                val changed = result!!
                // The people without an email, by their names in the lists of the screen.
                val names = loaded?.slots.orEmpty().filter { it.emaId != null }.associate { it.emaId!! to it.label() } +
                    loaded?.waiting.orEmpty().associate { it.emaId to it.name }
                DoneContent(
                    previous = tournament.numPlayers,
                    now = changed.tournament.numPlayers,
                    emailsSent = changed.emailsSent,
                    noEmail = changed.noEmail.map { names[it] ?: it },
                    emailFailed = changed.emailFailed.map { names[it] ?: it },
                    during = loaded?.takeIf { it.duringTournament }?.let { it.firstRoundToDraw..tournament.numRounds },
                    extraMeetings = changed.extraMeetings,
                    emailsAsked = form.sendEmails,
                    onClose = onBack,
                )
            }
            // The logo with a progress covers the screen while it loads.
            loaded == null -> Unit
            working -> WorkingContent(
                text = tries?.let { stringResource(Res.string.reg_draw_calculating, it) } ?: stringResource(Res.string.pc_saving),
                backup = tries != null && backup,
            )
            reviewing -> ReviewContent(
                summary = PlayerCountSummary.of(tournament, loaded, form),
                form = form,
                onFormChange = { form = it },
                onConfirm = { sure = true },
                // Back goes to the step before: the teams, when there is that step.
                onBack = { reviewing = false },
            )
            teaming && withTeams -> TeamsContent(
                data = loaded,
                form = form,
                onFormChange = { form = it },
                onContinue = { reviewing = true },
                onBack = { teaming = false },
            )
            else -> ChooseContent(
                tournament = tournament,
                data = loaded,
                form = form,
                // Other people leaving make other teams: the moves start again.
                onFormChange = { form = if (it.chosen != form.chosen) it.copy(teamMoves = emptyMap()) else it },
                onContinue = { if (withTeams) teaming = true else reviewing = true },
                onCancel = onBack,
            )
        }
    }

    if (sure && tournament != null && data != null) {
        SureDialog(
            rounds = data!!.takeIf { it.duringTournament }?.let { it.firstRoundToDraw..tournament.numRounds },
            onConfirm = {
                sure = false
                val loaded = data!!
                before = tournament
                working = true
                tries = 0
                scope.launch {
                    val removed = PlayerCountRules.removedSlots(form.chosen)
                    val target = form.targetOf(tournament)
                    val during = PlayerCountDuring.of(loaded, form.keepResults, form.teamPointsByRound, form.sendEmails)
                    val changed = presenter.change(tournament, loaded.slots, target, removed, form.waiting, form.teamMoves, during) {
                        tries = it.tried
                        backup = it.backup
                    }
                    when (changed) {
                        is AppResult.Success -> {
                            store.updateTournament(changed.value.tournament)
                            result = changed.value
                        }
                        is AppResult.Failure -> {
                            before = null
                            error = changed.error.toUiText()
                        }
                    }
                    working = false
                    tries = null
                }
            },
            onDismiss = { sure = false },
        )
    }
}

/**
 * The choice of the organizer: the people marked to leave (also with teams, Ernesto 24-nov), the tables added, and the people of the waiting
 * list who take the new places. Removing and adding never go together.
 */
internal data class PlayerCountForm(
    val chosen: Set<Int> = emptySet(),
    val addedTables: Int = 0,
    val waiting: List<String> = emptyList(),
    /** The search of the list: it only hides lines, the people marked stay marked. */
    val query: String = "",
    /** With teams, the people who stay and change team to complete one: slot to its new team. */
    val teamMoves: Map<Int, Int> = emptyMap(),
    /** During the tournament: the rounds played by the people who leave still count (else 0 in every round). */
    val keepResults: Boolean = true,
    /** During the tournament, with teams: the points of a person who changes team go to the team of each round. */
    val teamPointsByRound: Boolean = true,
    /** During the tournament: emails to the people who stay and the people who leave (Ernesto, 1-dic). */
    val sendEmails: Boolean = true,
) {
    /** True when, with teams, some team stays incomplete after the removal: the step Teams shows. */
    fun needsTeams(tournament: Tournament, data: PlayerCountData): Boolean = tournament.isTeams && chosen.isNotEmpty() && PlayerCountRules.incompleteTeams(data.players(), chosen).isNotEmpty()

    /** [slot] goes to [team]; back in its own team it is not a move. */
    fun movedTo(slot: PlayerCountSlot, team: Int): PlayerCountForm = copy(teamMoves = if (team == slot.team) teamMoves - slot.id else teamMoves + (slot.id to team))

    fun toggleChosen(id: Int, max: Int): PlayerCountForm = when {
        id in chosen -> copy(chosen = chosen - id)
        chosen.size < max && addedTables == 0 -> copy(chosen = chosen + id)
        else -> this
    }

    fun toggleWaiting(emaId: String, max: Int): PlayerCountForm = when {
        emaId in waiting -> copy(waiting = waiting - emaId)
        waiting.size < max -> copy(waiting = waiting + emaId)
        else -> this
    }

    /** One table more or less; the waiting people beyond the new places are unmarked. */
    fun withAddedTables(value: Int): PlayerCountForm = copy(addedTables = value, waiting = waiting.take(value * PlayerCountRules.STEP))

    fun targetOf(tournament: Tournament): Int = PlayerCountRules.targetOf(tournament.numPlayers, chosen.size, addedTables)

    companion object {
        /** Keeps the choice through a recreation of the screen, such as a rotation. */
        val Saver: Saver<PlayerCountForm, Any> = Saver(
            save = {
                listOf(
                    it.chosen.toList(),
                    it.addedTables,
                    it.waiting,
                    it.query,
                    it.teamMoves.flatMap { (slot, team) -> listOf(slot, team) },
                    it.keepResults,
                    it.teamPointsByRound,
                    it.sendEmails,
                )
            },
            restore = { saved ->
                val values = saved as List<*>
                PlayerCountForm(
                    chosen = (values[0] as List<*>).map { it as Int }.toSet(),
                    addedTables = values[1] as Int,
                    waiting = (values[2] as List<*>).map { it as String },
                    query = values[3] as String,
                    teamMoves = (values[4] as List<*>).map { it as Int }.chunked(2).associate { it[0] to it[1] },
                    keepResults = values.getOrNull(5) as? Boolean ?: true,
                    teamPointsByRound = values.getOrNull(6) as? Boolean ?: true,
                    sendEmails = values.getOrNull(7) as? Boolean ?: true,
                )
            },
        )
    }
}

/** What the review lists, worked out from the form. */
internal data class PlayerCountSummary(
    val from: Int,
    val to: Int,
    val rounds: Int,
    val isTeams: Boolean,
    val hasRegistrations: Boolean,
    val leaving: List<String>,
    /** The people who change team in the step Teams, as "#4 · Ana → Tigers". */
    val teamChanges: List<String> = emptyList(),
    val newSlots: Int,
    val fromWaiting: List<String>,
    /** During the tournament, the rounds drawn again; null before the first hand. */
    val roundsLeft: IntRange? = null,
) {
    companion object {
        fun of(tournament: Tournament, data: PlayerCountData, form: PlayerCountForm): PlayerCountSummary {
            val leaving = data.slots.filter { it.id in form.chosen }.map { it.label() }
            val teamNames = data.teams.associate { it.id to it.name }
            val changes = data.slots.filter { it.id in form.teamMoves && it.id !in form.chosen }.map { slot ->
                val team = form.teamMoves.getValue(slot.id)
                "${slot.label()} → ${teamNames[team] ?: "Team $team"}"
            }
            val waitingNames = data.waiting.associate { it.emaId to it.name }
            val target = form.targetOf(tournament)
            return PlayerCountSummary(
                from = tournament.numPlayers,
                to = target,
                rounds = tournament.numRounds,
                isTeams = tournament.isTeams,
                hasRegistrations = tournament.registration != null,
                leaving = leaving,
                teamChanges = changes,
                newSlots = PlayerCountRules.newSlots(tournament.numPlayers, target),
                fromWaiting = form.waiting.map { waitingNames[it] ?: it },
                roundsLeft = data.takeIf { it.duringTournament }?.let { it.firstRoundToDraw..tournament.numRounds },
            )
        }
    }
}

internal fun PlayerCountSlot.label(): String = "#$id · $name"

/** The slots as the rules of the domain read them: number and team. */
internal fun PlayerCountData.players(): List<TournamentPlayer> = slots.map { TournamentPlayer(it.id, it.name, it.team) }

/** The lines that match the search: by slot number, name, EMA number or the name of the team. */
internal fun PlayerCountSlot.matches(query: String, teamName: String? = null): Boolean = query.isBlank() ||
    "#$id $name ${emaId.orEmpty()} ${teamName.orEmpty()}".matchesSearch(query) ||
    id.toString() == query.trim().removePrefix("#")

internal fun PlayerCountWaiting.matches(query: String): Boolean = query.isBlank() || "$name $emaId".matchesSearch(query) || position.toString() == query.trim()

/** The top bar, the steps ([step] null hides them) and the content of each step, in the width of a form. */
@Composable
internal fun PlayerCountFrame(
    subtitle: String?,
    /** In place of [subtitle] when it does not fit: the short name of the tournament. */
    shortSubtitle: String? = null,
    step: Int?,
    isLoading: Boolean = false,
    /** With the step Teams, between choosing and reviewing. */
    withTeams: Boolean = false,
    /** During the tournament people only leave: the first step says so. */
    during: Boolean = false,
    onBack: (() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppScaffold(
        title = stringResource(Res.string.pc_top_bar),
        subtitle = subtitle,
        shortSubtitle = shortSubtitle,
        isLoading = isLoading,
        // It loads only at the start, while it has nothing to show: the logo with a progress covers it.
        contentLoading = isLoading,
        onBack = onBack,
        // The ⓘ is the first control: focused at once, it would open its tooltip.
        autoFocusFirst = false,
    ) {
        ScreenColumn(
            maxWidth = MtsTheme.contentWidth.screen,
            contentPadding = PaddingValues(horizontal = MtsTheme.layout.screenGutter, vertical = MtsTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
        ) {
            if (step != null) StepIndicator(step, withTeams, during)
            content()
        }
    }
}

/** The steps, with the current one highlighted: choose, (teams,) review, done. */
@Composable
private fun StepIndicator(current: Int, withTeams: Boolean, during: Boolean) {
    val labels = listOfNotNull(
        stringResource(if (during) Res.string.pc_step_choose_during else Res.string.pc_step_choose),
        if (withTeams) stringResource(Res.string.pc_step_teams) else null,
        stringResource(Res.string.pc_step_review),
        stringResource(Res.string.pc_step_done),
    )
    // On a phone only the current step has its name; the others keep their number.
    val compact = LocalCompactLayout.current
    // With big letters the circles grow with the numbers, and the name of the current step goes under them, centered,
    // so the line of steps does not squeeze it (Ernesto, 14-dic-2026).
    val nameBelow = compact && bigLetters()
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth().testTag("playerCountSteps"),
            horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            labels.forEachIndexed { index, label ->
                // A short line between the steps, not a divider.
                if (index > 0) Box(Modifier.width(24.dp).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                val active = index == current
                val colors = MaterialTheme.colorScheme
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.testTag("playerCountStep-$index")) {
                    Box(
                        modifier = Modifier
                            .size(24.dp.withTextScale())
                            .background(if (index <= current) colors.primary else colors.surfaceVariant, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "${index + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (index <= current) colors.onPrimary else colors.onSurfaceVariant,
                        )
                    }
                    if (!compact || (active && !nameBelow)) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge.emphasizedIf(active),
                            color = if (active) colors.onSurface else colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        if (nameBelow) {
            labels.getOrNull(current)?.let { label ->
                Text(label, style = MaterialTheme.typography.labelLarge.emphasized(), textAlign = TextAlign.Center, modifier = Modifier.padding(top = MtsTheme.spacing.xs))
            }
        }
    }
}

/** The first step: the tables now and after, the tables added and who leaves. Continue fits only in whole tables. */
@Composable
internal fun ColumnScope.ChooseContent(
    tournament: Tournament,
    data: PlayerCountData,
    form: PlayerCountForm,
    onFormChange: (PlayerCountForm) -> Unit,
    onContinue: () -> Unit,
    onCancel: () -> Unit,
) {
    val current = tournament.numPlayers
    val isTeams = tournament.isTeams
    val target = form.targetOf(tournament)
    val newSlots = PlayerCountRules.newSlots(current, target)
    val maxRemovable = PlayerCountRules.maxRemovable(current)
    val maxChosen = maxRemovable
    val complete = PlayerCountRules.isChoiceComplete(current, target, form.chosen, form.waiting)
    val teamNames = data.teams.associate { it.id to it.name }
    val adding = form.addedTables > 0
    val during = data.duringTournament
    val hugeLetters = LocalDensity.current.fontScale >= HUGE_LETTERS
    // The title of who leaves comes right under the rows of the waiting list.
    val afterWaiting = adding && tournament.registration != null && data.waiting.any { it.matches(form.query) }
    LazyColumnWithScrollbar(
        state = rememberLazyListState(),
        modifier = Modifier.weight(1f).fillMaxWidth().testTag("playerCountList"),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
        scrollbar = MtsScrollbar.Margin,
    ) {
        item(key = "summary") { NowAndAfter(current, target, during) }
        // During the tournament people only leave (Ernesto, 22-nov): the people who stay keep the rounds played.
        if (during) {
            item(key = "during") {
                InfoNotice(
                    stringResource(Res.string.pc_during_notice, roundsText(data.firstRoundToDraw..tournament.numRounds)),
                    Modifier.testTag("playerCountDuring"),
                )
            }
        }
        if (!during) {
            item(key = "come") {
                Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                    // The title in the middle of the line, as the views of the "By round" cards (Ernesto, 15-dic-2026).
                    // At huge letters the line "After the change" above ends with the room of its letters: sm more below
                    // keeps the line in the middle (Ernesto, 14-dic-2026: always symmetric).
                    val roomBelow = if (hugeLetters && target % PlayerCountRules.STEP == 0) MtsTheme.spacing.sm else 0.dp
                    MtsTitledDivider(stringResource(Res.string.pc_come_title), Modifier.padding(bottom = roomBelow), style = MaterialTheme.typography.titleMedium.emphasized(), color = Color.Unspecified, allCaps = false)
                    AddTables(
                        added = form.addedTables,
                        canAdd = form.chosen.isEmpty() && PlayerCountRules.canAddTable(current, form.addedTables),
                        // Why − and + do nothing, on the button itself: − only takes back the tables added here.
                        lessDisabledReason = if (maxChosen == 0) {
                            stringResource(Res.string.pc_minimum, current)
                        } else {
                            stringResource(Res.string.pc_less_disabled)
                        },
                        moreDisabledReason = if (form.chosen.isNotEmpty()) stringResource(Res.string.pc_add_locked) else null,
                        onChange = { onFormChange(form.withAddedTables(it)) },
                    )
                    when {
                        form.chosen.isNotEmpty() -> InfoNotice(stringResource(Res.string.pc_add_locked), Modifier.testTag("playerCountAddLocked"))
                        adding -> Hint(
                            if (isTeams) {
                                pluralStringResource(Res.plurals.pc_new_teams, newSlots / PlayerCountRules.STEP, newSlots / PlayerCountRules.STEP)
                            } else {
                                pluralStringResource(Res.plurals.pc_new_slots, newSlots, newSlots)
                            },
                        )
                    }
                }
            }
        }
        if (adding && tournament.registration != null) {
            item(key = "waiting-title") {
                Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                    ChoiceHeader(pluralStringResource(Res.plurals.pc_waiting_title, newSlots, newSlots))
                    if (data.waiting.isEmpty()) Hint(stringResource(Res.string.pc_waiting_none)) else ChoiceSearch(form, onFormChange)
                }
            }
            val shown = data.waiting.filter { it.matches(form.query) }
            if (shown.isEmpty() && form.query.isNotBlank()) item(key = "waiting-none") { Hint(stringResource(Res.string.pc_no_match)) }
            items(shown, key = { "waiting-${it.emaId}" }) { person ->
                ListItemMotion {
                    ChoiceRow(
                        title = "${person.position}. ${person.name}",
                        detail = person.emaId,
                        checked = person.emaId in form.waiting,
                        enabled = true,
                        tag = "playerCountWaiting-${person.emaId}",
                        onToggle = { onFormChange(form.toggleWaiting(person.emaId, newSlots)) },
                    )
                }
            }
        }
        item(key = "leave") {
            Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                // Under the rows of the waiting list, whose touch area reaches past their text, xs more below keeps the
                // line in the middle.
                MtsTitledDivider(stringResource(Res.string.pc_leave_people), Modifier.padding(bottom = if (afterWaiting) MtsTheme.spacing.xs else 0.dp), style = MaterialTheme.typography.titleMedium.emphasized(), color = Color.Unspecified, allCaps = false)
                MarkedStatus(current, form.chosen.size)
                if (isTeams) Hint(stringResource(Res.string.pc_leave_people_teams))
                when {
                    adding -> InfoNotice(stringResource(Res.string.pc_remove_locked), Modifier.testTag("playerCountRemoveLocked"))
                    maxChosen == 0 -> InfoNotice(stringResource(Res.string.pc_minimum, current), Modifier.testTag("playerCountMinimum"))
                }
                if (!adding && maxChosen > 0) ChoiceSearch(form, onFormChange)
            }
        }
        if (!adding && maxChosen > 0) {
            val full = form.chosen.size >= maxChosen
            val shown = data.slots.filter { it.matches(form.query, teamNames[it.team]) }
            if (shown.isEmpty() && form.query.isNotBlank()) item(key = "slots-none") { Hint(stringResource(Res.string.pc_no_match)) }
            items(shown, key = { "slot-${it.id}" }) { slot ->
                ListItemMotion {
                    val checked = slot.id in form.chosen
                    // With teams, the team of each person under the name, so the organizer sees which teams break.
                    val team = if (isTeams) teamNames[slot.team] ?: "Team ${slot.team}" else null
                    ChoiceRow(
                        title = if (slot.emaId == null) stringResource(Res.string.pc_empty_slot, slot.id) else slot.label(),
                        detail = listOfNotNull(team, slot.emaId).joinToString(" · ").ifEmpty { null },
                        checked = checked,
                        enabled = checked || !full,
                        tag = "playerCountSlot-${slot.id}",
                        onToggle = { onFormChange(form.toggleChosen(slot.id, maxChosen)) },
                    )
                }
            }
        }
    }
    MtsDialogButtons {
        Button(
            onClick = onContinue,
            enabled = complete,
            buttonModifier = Modifier.testTag("playerCountContinue"),
        ) { ButtonText(stringResource(Res.string.pc_continue)) }
        TextButton(onClick = onCancel) { ButtonText(stringResource(Res.string.cancel)) }
    }
}

/** "Now" and "After the change", with what a change does in the info icon of "Now". */
@Composable
private fun NowAndAfter(current: Int, target: Int, during: Boolean = false) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // What a change does is in a tooltip (Ernesto, 14-dic-2026: no explanatory text on screen).
            TextWithInfo(
                stringResource(Res.string.pc_now, current, current / PlayerCountRules.STEP),
                stringResource(if (during) Res.string.pc_info_during else Res.string.pc_info),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Start,
                modifier = Modifier.testTag("playerCountNow"),
            )
            // A number that does not fit in tables of 4 is not a tournament: the line waits until it fits.
            if (target % PlayerCountRules.STEP == 0) {
                Text(
                    stringResource(Res.string.pc_after, target, target / PlayerCountRules.STEP),
                    style = MaterialTheme.typography.bodyLarge.emphasized(),
                    color = if (target != current) MtsTheme.colors.link else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("playerCountTarget"),
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    // Titles centered (Ernesto, 14-dic-2026).
    Text(text, Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleMedium.emphasized(), textAlign = TextAlign.Center)
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** "Marked 7: mark 1 more or unmark 3". Colored when it fits in whole tables. */
@Composable
private fun MarkedStatus(current: Int, marked: Int) {
    val fit = PlayerCountRules.markedFit(current, marked)
    val text = when {
        marked == 0 -> stringResource(Res.string.pc_marked_none)
        fit.fits -> stringResource(Res.string.pc_marked_fits, marked, marked / PlayerCountRules.STEP)
        fit.missing > 0 -> stringResource(Res.string.pc_marked_more_or_less, marked, fit.missing, fit.extra)
        else -> stringResource(Res.string.pc_marked_less, marked, fit.extra)
    }
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium.emphasized(),
        color = when {
            marked == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
            fit.fits -> MtsTheme.colors.link
            else -> MaterialTheme.colorScheme.error
        },
        modifier = Modifier.testTag("playerCountChosen"),
    )
}

/** − tables added +, with whole tables of 4. */
@Composable
private fun AddTables(
    added: Int,
    canAdd: Boolean,
    lessDisabledReason: String,
    moreDisabledReason: String?,
    onChange: (Int) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        AppTooltipBox(lessDisabledReason, enabled = added == 0) {
            FocusedIconButton(
                onClick = { onChange(added - 1) },
                enabled = added > 0,
                buttonModifier = Modifier.stepBorder(added > 0).testTag("playerCountLess"),
            ) { Icon(Icons.Default.Remove, contentDescription = stringResource(Res.string.pc_remove_table)) }
        }
        Text(
            stringResource(Res.string.pc_added_tables, added),
            modifier = Modifier.padding(horizontal = 16.dp).testTag("playerCountAdded"),
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
        )
        AppTooltipBox(moreDisabledReason.orEmpty(), enabled = !canAdd && moreDisabledReason != null) {
            FocusedIconButton(
                onClick = { onChange(added + 1) },
                enabled = canAdd,
                buttonModifier = Modifier.stepBorder(canAdd).testTag("playerCountMore"),
            ) { Icon(Icons.Default.Add, contentDescription = stringResource(Res.string.pc_add_table)) }
        }
    }
}

/** The search field of the lists, with the short hint of every search of the app. */
@Composable
private fun ChoiceSearch(form: PlayerCountForm, onFormChange: (PlayerCountForm) -> Unit) {
    AdminSearchField(
        value = form.query,
        onValueChange = { onFormChange(form.copy(query = it)) },
        modifier = Modifier.fillMaxWidth(),
        tag = "playerCountSearch",
    )
}

@Composable
private fun ChoiceHeader(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall.emphasized())
}

/** The outline of the − and + buttons, as an outlined icon button. */
@Composable
private fun Modifier.stepBorder(enabled: Boolean): Modifier {
    val outline = MaterialTheme.colorScheme.outline
    return border(1.dp, if (enabled) outline else outline.copy(alpha = 0.38f), CircleShape)
}

/** A whole line that toggles, with its checkbox. */
@Composable
private fun ChoiceRow(title: String, detail: String?, checked: Boolean, enabled: Boolean, tag: String, onToggle: () -> Unit) {
    MtsCheckboxRow(
        checked = checked,
        onCheckedChange = { onToggle() },
        modifier = Modifier.fillMaxWidth().testTag(tag),
        enabled = enabled,
        gap = 12.dp,
        contentPadding = PaddingValues(vertical = 4.dp),
        controlPadding = 0.dp,
    ) {
        Column(Modifier.weight(1f)) {
            val color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            Text(title, style = MaterialTheme.typography.bodyLarge, color = color)
            if (!detail.isNullOrBlank()) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * With teams, the step between choosing and reviewing: the teams that lost people, with who is left in each. Each
 * person can go to another of those teams, and Propose completes them with few moves (Ernesto, 22 and 24-nov).
 */
@Composable
internal fun ColumnScope.TeamsContent(
    data: PlayerCountData,
    form: PlayerCountForm,
    onFormChange: (PlayerCountForm) -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit,
) {
    val players = data.players()
    val teamNames = data.teams.associate { it.id to it.name }
    fun nameOf(team: Int) = teamNames[team] ?: "Team $team"
    // By hand, every team can take part (Ernesto, 1-dic): a person of a complete team leaves room for another one.
    var allTeams by rememberSaveable { mutableStateOf(false) }
    // The teams in play: the incomplete ones, and the ones a move touched (complete now, or left without people).
    val involved = (
        PlayerCountRules.incompleteTeams(players, form.chosen).keys +
            form.teamMoves.values +
            data.slots.filter { it.id in form.teamMoves }.map { it.team } +
            (if (allTeams) PlayerCountRules.teamsAfter(players, form.chosen, form.teamMoves).keys else emptySet())
        ).distinct().sorted()
    val after = PlayerCountRules.teamsAfter(players, form.chosen, form.teamMoves).filterKeys { it in involved }
    val open = PlayerCountRules.incompleteTeams(players, form.chosen, form.teamMoves)
    val slotsById = data.slots.associateBy { it.id }
    val bigLetters = LocalDensity.current.fontScale >= LARGE_TEXT_SCALE
    // Drag and drop (Ernesto, 24-nov): a person is dragged by the handle on the left and dropped on a team that has
    // room. The button on the right does the same with the keyboard.
    val teamBounds = remember { mutableStateMapOf<Int, Rect>() }
    var dragged by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var dragPointer by remember { mutableStateOf<Offset?>(null) }
    fun canTake(team: Int, from: Int) = team == from || (after[team]?.size ?: 0) < PlayerCountRules.STEP
    val dropTeam = dragPointer?.let { pointer -> teamBounds.entries.firstOrNull { it.value.contains(pointer) }?.key }
    ScrollableColumnWithScrollbar(
        state = rememberScrollState(),
        // It reaches the edges of the window, so its shadows take the whole width; the margins go inside.
        modifier = Modifier.weight(1f).fillMaxWidth().screenFullBleed().testTag("playerCountTeams"),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
        scrollbar = MtsScrollbar.Overlay,
        contentPadding = screenListPadding(),
    ) {
        SectionTitle(stringResource(Res.string.pc_teams_title))
        Text(
            if (open.isEmpty()) stringResource(Res.string.pc_teams_complete) else stringResource(Res.string.pc_teams_incomplete, open.size),
            style = MaterialTheme.typography.bodyMedium.emphasized(),
            color = if (open.isEmpty()) MtsTheme.colors.link else MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("playerCountTeamsStatus"),
        )
        // With large text the two buttons do not fit side by side: Undo goes below instead of being squeezed into a
        // column of single letters that stretches the row above and below "Complete the teams".
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = { onFormChange(form.copy(teamMoves = PlayerCountRules.proposeTeams(players, form.chosen, form.teamMoves))) },
                enabled = open.size >= 2,
                buttonModifier = Modifier.testTag("playerCountPropose"),
            ) { ButtonText(stringResource(Res.string.pc_teams_propose)) }
            TextButton(
                onClick = { onFormChange(form.copy(teamMoves = emptyMap())) },
                enabled = form.teamMoves.isNotEmpty(),
                modifier = Modifier.testTag("playerCountTeamsReset"),
            ) { ButtonText(stringResource(Res.string.pc_teams_reset)) }
            InfoTip(stringResource(Res.string.pc_teams_propose_info))
        }
        // The info icon goes beside the line of the switch, which is one control.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            MtsSwitchRow(
                checked = allTeams,
                onCheckedChange = { allTeams = it },
                modifier = Modifier.weight(1f).testTag("playerCountTeamsAll"),
            ) {
                Text(stringResource(Res.string.pc_teams_all), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            }
            InfoTip(stringResource(Res.string.pc_teams_all_info), Modifier.padding(start = 4.dp))
        }
        after.forEach { (team, members) ->
            val from = dragged?.let { id -> after.entries.first { id in it.value }.key }
            val target = from != null && dropTeam == team && team != from && canTake(team, from)
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { teamBounds[team] = it.boundsInRoot() }
                    .background(if (target) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                    .testTag("playerCountTeam-$team"),
            ) {
                // The members above end with their chips; the name of the team under the line is plain text: md more
                // below keeps the line in the middle (Ernesto, 14-dic-2026).
                MtsDivider(Modifier.padding(bottom = MtsTheme.spacing.md))
                Text(
                    stringResource(Res.string.pc_team_count, nameOf(team), members.size),
                    style = MaterialTheme.typography.titleSmall.emphasized(),
                    color = if (members.size < PlayerCountRules.STEP) MaterialTheme.colorScheme.error else MtsTheme.colors.link,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                members.forEach { id ->
                    key(id) {
                        val slot = slotsById.getValue(id)
                        var rowOrigin by remember { mutableStateOf(Offset.Zero) }
                        val isDragged = dragged == id
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .zIndex(if (isDragged) 1f else 0f)
                                .graphicsLayer {
                                    if (isDragged) {
                                        translationX = dragOffset.x
                                        translationY = dragOffset.y
                                        shadowElevation = 8.dp.toPx()
                                    }
                                }
                                .background(if (isDragged) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                                .onGloballyPositioned { rowOrigin = it.positionInRoot() },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Default.DragIndicator,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .testTag("playerCountDrag-$id")
                                    .pointerInput(id, team, form) {
                                        detectDragGestures(
                                            onDragStart = { start ->
                                                dragged = id
                                                dragOffset = Offset.Zero
                                                // The pointer in the root: the handle sits at the start of the row.
                                                dragPointer = rowOrigin + start
                                            },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                dragOffset += amount
                                                dragPointer = dragPointer?.plus(amount)
                                            },
                                            onDragEnd = {
                                                val to = dragPointer?.let { pointer -> teamBounds.entries.firstOrNull { it.value.contains(pointer) }?.key }
                                                if (to != null && to != team && canTake(to, team)) onFormChange(form.movedTo(slot, to))
                                                dragged = null
                                                dragPointer = null
                                                dragOffset = Offset.Zero
                                            },
                                            onDragCancel = {
                                                dragged = null
                                                dragPointer = null
                                                dragOffset = Offset.Zero
                                            },
                                        )
                                    },
                            )
                            val picker = @Composable {
                                TeamPicker(
                                    slotId = id,
                                    current = team,
                                    options = involved.map { it to (after[it]?.size ?: 0) },
                                    nameOf = ::nameOf,
                                    onPick = { onFormChange(form.movedTo(slot, it)) },
                                )
                            }
                            // With big letters "#1 ·" and the name went down word by word beside the team: the name
                            // takes the whole width and the team goes under it (Ernesto, 14-dic-2026).
                            if (bigLetters) {
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                    TeamSlotName(slot, Modifier.fillMaxWidth())
                                    picker()
                                }
                            } else {
                                TeamSlotName(slot, Modifier.weight(1f))
                                picker()
                            }
                        }
                    }
                }
            }
        }
    }
    MtsDialogButtons {
        // No team may stay incomplete after this step (Ernesto, 24-nov).
        Button(
            onClick = onContinue,
            enabled = open.isEmpty(),
            buttonModifier = Modifier.testTag("playerCountTeamsContinue"),
        ) { ButtonText(stringResource(Res.string.pc_continue)) }
        TextButton(onClick = onBack, modifier = Modifier.testTag("playerCountTeamsBack")) { ButtonText(stringResource(Res.string.pc_back)) }
    }
}

/**
 * A person in the step Teams: the id on the left, apart from the name, like in the tables (Ernesto, 14-dic-2026); the
 * name in up to two lines without breaking words. Tests and screen readers read it as "#1 · Name".
 */
@Composable
private fun TeamSlotName(slot: PlayerCountSlot, modifier: Modifier = Modifier) {
    val whole = if (slot.emaId == null) stringResource(Res.string.pc_empty_slot, slot.id) else slot.label()
    Row(
        modifier.clearAndSetSemantics { text = AnnotatedString(whole) },
        horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("#${slot.id}", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        if (slot.emaId == null) {
            Text(whole.substringAfter(" · "), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            NameText(slot.name, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodyLarge, emphasized = false)
        }
    }
}

/** The team of a person in the step Teams: a button with its name, and a menu of the teams in play with how many they have. */
@Composable
private fun TeamPicker(slotId: Int, current: Int, options: List<Pair<Int, Int>>, nameOf: (Int) -> String, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { open = true },
            buttonModifier = Modifier.testTag("playerCountMove-$slotId"),
        ) { ButtonText(nameOf(current)) }
        MtsDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (team, count) ->
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.pc_team_count, nameOf(team), count)) },
                    enabled = team == current || count < PlayerCountRules.STEP,
                    modifier = Modifier.testTag("playerCountMoveTo-$slotId-$team"),
                    onClick = {
                        open = false
                        if (team != current) onPick(team)
                    },
                )
            }
        }
    }
}

/**
 * The second step: what the new draw deletes, adds and keeps, and how the draw works. During the tournament, also
 * what the head referee chooses for the points ([form]).
 */
@Composable
internal fun ColumnScope.ReviewContent(
    summary: PlayerCountSummary,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
    form: PlayerCountForm = PlayerCountForm(),
    onFormChange: (PlayerCountForm) -> Unit = {},
) {
    val rounds = summary.roundsLeft
    if (rounds != null) {
        DuringReviewContent(summary, rounds, form, onFormChange, onConfirm, onBack)
        return
    }
    var showDrawExplanation by remember { mutableStateOf(false) }
    ScrollableColumnWithScrollbar(
        state = rememberScrollState(),
        // It reaches the edges of the window, so its shadows take the whole width; the margins go inside.
        modifier = Modifier.weight(1f).fillMaxWidth().screenFullBleed().testTag("playerCountConfirm"),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
        scrollbar = MtsScrollbar.Overlay,
        contentPadding = screenListPadding(),
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(Res.string.pc_confirm_title), style = MaterialTheme.typography.titleLarge.emphasized().holdingTitle())
            Text(
                stringResource(Res.string.pc_from_to, summary.from, summary.to),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BulletGroup(
            stringResource(Res.string.pc_removed_label),
            buildList {
                add(stringResource(Res.string.pc_removed_tables, summary.rounds))
                if (summary.leaving.isNotEmpty()) {
                    // Each person and each team on its own line, under its bullet (Ernesto, 24-nov).
                    add(BulletItem(stringResource(Res.string.pc_removed_people), summary.leaving, "playerCountLeaving"))
                    if (summary.teamChanges.isNotEmpty()) {
                        add(BulletItem(stringResource(Res.string.pc_team_changes), summary.teamChanges, "playerCountTeamChanges"))
                    }
                    if (summary.hasRegistrations) add(stringResource(Res.string.pc_removed_registrations))
                }
            },
        )
        if (summary.newSlots > 0) {
            BulletGroup(
                stringResource(Res.string.pc_added_label),
                buildList {
                    val empty = summary.newSlots - summary.fromWaiting.size
                    if (summary.isTeams) {
                        add(pluralStringResource(Res.plurals.pc_added_teams, summary.newSlots / PlayerCountRules.STEP, summary.newSlots / PlayerCountRules.STEP))
                    } else if (empty > 0) {
                        add(pluralStringResource(Res.plurals.pc_added_slots, empty, empty))
                    }
                    if (summary.fromWaiting.isNotEmpty()) {
                        add(BulletItem(stringResource(Res.string.pc_added_waiting), summary.fromWaiting, "playerCountFromWaiting"))
                    }
                },
            )
        }
        BulletGroup(
            stringResource(Res.string.pc_kept_label),
            buildList {
                add(stringResource(Res.string.pc_kept_people))
                if (summary.isTeams) add(stringResource(Res.string.pc_kept_teams))
                add(stringResource(Res.string.pc_kept_rounds))
            },
        )
        Text(
            stringResource(Res.string.pc_note),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            DrawExplanationButton(onClick = { showDrawExplanation = true })
        }
    }
    MtsDialogButtons {
        Button(
            onClick = onConfirm,
            colors = MtsButtons.destructiveColors(),
            buttonModifier = Modifier.testTag("playerCountConfirmButton"),
        ) { ButtonText(stringResource(Res.string.pc_confirm)) }
        TextButton(onClick = onBack, modifier = Modifier.testTag("playerCountBack")) { ButtonText(stringResource(Res.string.pc_back)) }
    }
    if (showDrawExplanation) {
        DrawExplanationDialog(onDismiss = { showDrawExplanation = false })
    }
}

/**
 * The review during the tournament: the rounds drawn again, the rounds kept as they were played, the people who leave
 * (struck through in the rankings, never deleted), and the two choices of the head referee (Ernesto, 22-nov): whether
 * the rounds played by the people who leave count, and, with team changes, which team gets the points of each round.
 */
@Composable
private fun ColumnScope.DuringReviewContent(
    summary: PlayerCountSummary,
    rounds: IntRange,
    form: PlayerCountForm,
    onFormChange: (PlayerCountForm) -> Unit,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
) {
    var showDrawExplanation by remember { mutableStateOf(false) }
    ScrollableColumnWithScrollbar(
        state = rememberScrollState(),
        // It reaches the edges of the window, so its shadows take the whole width; the margins go inside.
        modifier = Modifier.weight(1f).fillMaxWidth().screenFullBleed().testTag("playerCountConfirm"),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
        scrollbar = MtsScrollbar.Overlay,
        contentPadding = screenListPadding(),
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(Res.string.pc_confirm_title), style = MaterialTheme.typography.titleLarge.emphasized().holdingTitle())
            Text(
                stringResource(Res.string.pc_from_to, summary.from, summary.to),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BulletGroup(
            stringResource(Res.string.pc_drawn_again_label),
            listOf(stringResource(Res.string.pc_drawn_again_rounds, roundsText(rounds))),
            "playerCountDrawnAgain",
        )
        BulletGroup(
            stringResource(Res.string.pc_leave_label),
            buildList {
                add(BulletItem(stringResource(Res.string.pc_leave_struck), summary.leaving, "playerCountLeaving"))
                if (summary.teamChanges.isNotEmpty()) {
                    add(BulletItem(stringResource(Res.string.pc_team_changes), summary.teamChanges, "playerCountTeamChanges"))
                }
            },
        )
        BulletGroup(
            stringResource(Res.string.pc_kept_label),
            buildList {
                if (rounds.first > 1) add(stringResource(Res.string.pc_kept_played_rounds, rounds.first - 1))
                add(stringResource(Res.string.pc_kept_people_during))
                if (summary.isTeams) add(stringResource(Res.string.pc_kept_teams))
                add(stringResource(Res.string.pc_kept_rounds))
            },
        )
        PointsChoice(
            title = stringResource(Res.string.pc_points_leave_title),
            first = stringResource(Res.string.pc_points_keep),
            second = stringResource(Res.string.pc_points_annul),
            firstChosen = form.keepResults,
            tag = "playerCountKeepResults",
            onChoose = { onFormChange(form.copy(keepResults = it)) },
        )
        if (summary.teamChanges.isNotEmpty()) {
            PointsChoice(
                title = stringResource(Res.string.pc_points_team_title),
                first = stringResource(Res.string.pc_points_team_by_round),
                second = stringResource(Res.string.pc_points_team_new),
                firstChosen = form.teamPointsByRound,
                tag = "playerCountTeamPoints",
                onChoose = { onFormChange(form.copy(teamPointsByRound = it)) },
            )
        }
        PointsChoice(
            title = stringResource(Res.string.pc_emails_title),
            first = stringResource(Res.string.pc_emails_send),
            second = stringResource(Res.string.pc_emails_skip),
            firstChosen = form.sendEmails,
            tag = "playerCountSendEmails",
            onChoose = { onFormChange(form.copy(sendEmails = it)) },
        )
        Text(
            stringResource(Res.string.pc_note_during),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            DrawExplanationButton(onClick = { showDrawExplanation = true })
        }
    }
    MtsDialogButtons {
        Button(
            onClick = onConfirm,
            colors = MtsButtons.destructiveColors(),
            buttonModifier = Modifier.testTag("playerCountConfirmButton"),
        ) { ButtonText(stringResource(Res.string.pc_confirm)) }
        TextButton(onClick = onBack, modifier = Modifier.testTag("playerCountBack")) { ButtonText(stringResource(Res.string.pc_back)) }
    }
    if (showDrawExplanation) {
        DrawExplanationDialog(onDismiss = { showDrawExplanation = false })
    }
}

/** A choice of the head referee between two ways, as two radio lines under a title. [onChoose] gets true for [first]. */
@Composable
private fun PointsChoice(title: String, first: String, second: String, firstChosen: Boolean, tag: String, onChoose: (Boolean) -> Unit) {
    Column(Modifier.fillMaxWidth().selectableGroup().testTag(tag), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.bodyMedium.emphasized())
        listOf(true to first, false to second).forEach { (value, label) ->
            MtsRadioRow(
                selected = firstChosen == value,
                onClick = { onChoose(value) },
                modifier = Modifier.fillMaxWidth().testTag("$tag-$value"),
                gap = 12.dp,
                contentPadding = PaddingValues(vertical = 6.dp),
                controlPadding = 0.dp,
            ) {
                Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** The last word before the draw: it cannot be undone. [rounds]: during the tournament, the rounds drawn again. */
@Composable
internal fun SureDialog(rounds: IntRange? = null, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    TrackedDialog("PlayerCountSure") {
        AlertDialog(
            modifier = Modifier.appFocusGroup().testTag("playerCountSure"),
            onDismissRequest = onDismiss,
            title = { ClosableDialogTitle(stringResource(Res.string.pc_confirm_title), onClose = onDismiss) },
            text = {
                MtsDialogText(
                    if (rounds == null) stringResource(Res.string.pc_sure_text) else stringResource(Res.string.pc_sure_text_during, roundsText(rounds)),
                )
            },
            confirmButton = {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Button(
                        onClick = onConfirm,
                        colors = MtsButtons.destructiveColors(),
                        buttonModifier = Modifier.testTag("playerCountSureButton"),
                    ) { ButtonText(stringResource(Res.string.pc_confirm)) }
                }
            },
        )
    }
}

/** A bullet line with its own list under it, one entry per line (people, teams). */
private class BulletItem(val text: String, val lines: List<String>, val tag: String)

/** A label and its bullet lines: a String, or a [BulletItem]. Each line hangs under its bullet. */
@Composable
private fun BulletGroup(label: String, items: List<Any>, tag: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = if (tag == null) Modifier else Modifier.testTag(tag)) {
        Text(label, style = MaterialTheme.typography.bodyMedium.emphasized())
        items.forEach { item ->
            Row {
                Text("•", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(16.dp))
                if (item is BulletItem) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(item.text, style = MaterialTheme.typography.bodyMedium)
                        item.lines.forEachIndexed { index, line ->
                            Row {
                                Text("◦", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(16.dp))
                                Text(line, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("${item.tag}-$index"))
                            }
                        }
                    }
                } else {
                    Text(item.toString(), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/** The draw and the save are running: the tries and, after the time limit of the first way, the second way. */
@Composable
internal fun WorkingContent(text: String, backup: Boolean) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = MtsTheme.spacing.xl).testTag("playerCountWorking"),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
    ) {
        MtsDialogText(text)
        if (backup) DrawBackupRunningNote()
        LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}

@Composable
internal fun ColumnScope.DoneContent(
    previous: Int,
    now: Int,
    emailsSent: Int,
    noEmail: List<String>,
    emailFailed: List<String>,
    onClose: () -> Unit,
    /** During the tournament, the rounds drawn again. */
    during: IntRange? = null,
    /** During the tournament: the organizer asked for the emails; without them, a reminder to tell the room. */
    emailsAsked: Boolean = true,
    /** The meetings allowed beyond the rule to draw the rounds left in time. */
    extraMeetings: Int = 0,
) {
    ScrollableColumnWithScrollbar(
        state = rememberScrollState(),
        // It reaches the edges of the window, so its shadows take the whole width; the margins go inside.
        modifier = Modifier.weight(1f).fillMaxWidth().screenFullBleed().testTag("playerCountDone"),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
        scrollbar = MtsScrollbar.Overlay,
        contentPadding = screenListPadding(),
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(Res.string.pc_done_title), style = MaterialTheme.typography.titleLarge.emphasized().holdingTitle())
            Text(
                stringResource(Res.string.pc_from_to, previous, now),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (during != null) {
            MtsDialogText(stringResource(Res.string.pc_done_text_during, roundsText(during)))
            if (extraMeetings > 0) InfoNotice(stringResource(Res.string.pc_done_extra_meetings), Modifier.testTag("playerCountExtraMeetings"))
            if (!emailsAsked) {
                MtsDialogText(stringResource(Res.string.pc_done_tell_room), modifier = Modifier.testTag("playerCountTellRoom"))
                return@ScrollableColumnWithScrollbar
            }
        } else {
            MtsDialogText(stringResource(Res.string.pc_done_text, now))
        }
        MtsDialogText(pluralStringResource(Res.plurals.pc_emails_sent, emailsSent, emailsSent), modifier = Modifier.testTag("playerCountEmailsSent"))
        // The organizer tells these people by hand: they have no email, or the email failed.
        if (noEmail.isNotEmpty()) BulletGroup(stringResource(Res.string.pc_emails_none), noEmail, "playerCountNoEmail")
        if (emailFailed.isNotEmpty()) BulletGroup(stringResource(Res.string.pc_emails_failed), emailFailed, "playerCountEmailFailed")
    }
    MtsDialogButtons {
        Button(onClick = onClose, buttonModifier = Modifier.testTag("playerCountClose")) { ButtonText(stringResource(Res.string.close)) }
    }
}

/** Why the number of players cannot change now. */
@Composable
internal fun ColumnScope.LockedContent(blocker: PlayerCountBlocker, onClose: () -> Unit) {
    Column(
        modifier = Modifier.weight(1f).fillMaxWidth().padding(top = MtsTheme.spacing.xl).testTag("playerCountLocked"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
    ) {
        Text(
            stringResource(Res.string.pc_locked_title),
            style = MaterialTheme.typography.titleLarge.emphasized().holdingTitle(),
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(
                when (blocker) {
                    PlayerCountBlocker.NO_ROUNDS_LEFT -> Res.string.pc_locked_no_rounds_left
                    PlayerCountBlocker.COMPLETED -> Res.string.pc_locked_completed
                    PlayerCountBlocker.DRAW_PENDING -> Res.string.pc_locked_pending
                },
            ),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(MtsTheme.spacing.sm))
        OutlinedButton(onClick = onClose) { ButtonText(stringResource(Res.string.close)) }
    }
}

/** The rounds of [rounds] after "the tables": "of rounds 3 to 5", or "of round 5" when it is only one. */
@Composable
private fun roundsText(rounds: IntRange): String = if (rounds.first == rounds.last) {
    stringResource(Res.string.pc_round_one, rounds.first)
} else {
    stringResource(Res.string.pc_rounds_span, rounds.first, rounds.last)
}
