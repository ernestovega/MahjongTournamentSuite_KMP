package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.PlayerCountOutcome
import com.etologic.mahjongtournamentsuite.domain.model.PlayerCountRules
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.InfoTip
import com.etologic.mahjongtournamentsuite.presentation.components.LARGE_TEXT_SCALE
import com.etologic.mahjongtournamentsuite.presentation.components.LoadMissingSession
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDivider
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSwitchRow
import com.etologic.mahjongtournamentsuite.presentation.components.PlatformBackHandler
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn
import com.etologic.mahjongtournamentsuite.presentation.components.ScrollableColumnWithScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.screenFullBleed
import com.etologic.mahjongtournamentsuite.presentation.components.screenListPadding
import com.etologic.mahjongtournamentsuite.presentation.presenter.PlayerCountData
import com.etologic.mahjongtournamentsuite.presentation.presenter.PlayerCountDuring
import com.etologic.mahjongtournamentsuite.presentation.presenter.PlayerCountPresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.PlayerCountSlot
import com.etologic.mahjongtournamentsuite.presentation.presenter.PlayerCountWaiting
import com.etologic.mahjongtournamentsuite.presentation.store.AppMemoryStore
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.bigLetters
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.matchesSearch
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.pc_back
import mahjongtournamentsuite.adminapp.generated.resources.pc_continue
import mahjongtournamentsuite.adminapp.generated.resources.pc_saving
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
import mahjongtournamentsuite.adminapp.generated.resources.reg_draw_calculating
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
        CountSectionTitle(stringResource(Res.string.pc_teams_title))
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
