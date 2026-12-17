package com.etologic.mahjongtournamentsuite.presentation.presenter

import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistration
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistrations
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.PlayerCountOutcome
import com.etologic.mahjongtournamentsuite.domain.model.PlayerWithdrawal
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationErrorCode
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTeam
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerRepository
import com.etologic.mahjongtournamentsuite.domain.repository.RegistrationRepository
import com.etologic.mahjongtournamentsuite.domain.usecase.DrawTournamentScheduleUseCase
import com.etologic.mahjongtournamentsuite.presentation.screen.FakeTournamentRepository
import com.etologic.mahjongtournamentsuite.presentation.screen.syncHands
import com.etologic.mahjongtournamentsuite.presentation.screen.syncTable
import kotlinx.coroutines.test.runTest
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlayerCountPresenterTest {
    private val individual = Tournament(id = "t1", name = "Open", isTeams = false, numPlayers = 20, numRounds = 3)

    private fun players(registry: List<Player> = emptyList()): PlayerRepository = Proxy.newProxyInstance(
        PlayerRepository::class.java.classLoader,
        arrayOf(PlayerRepository::class.java),
    ) { _, method, _ ->
        if (method.name == "listPlayers") AppResult.Success(registry) else AppResult.Failure(AppError.Unexpected("unused"))
    } as PlayerRepository

    private fun registrations(list: AdminRegistrations?, calls: MutableList<String> = mutableListOf()): RegistrationRepository = Proxy.newProxyInstance(
        RegistrationRepository::class.java.classLoader,
        arrayOf(RegistrationRepository::class.java),
    ) { _, method, _ ->
        calls += method.name
        if (method.name == "loadAdminList" && list != null) AppResult.Success(list) else AppResult.Failure(AppError.Network)
    } as RegistrationRepository

    private fun presenter(
        tournaments: FakeTournamentRepository,
        registry: List<Player> = emptyList(),
        list: AdminRegistrations? = null,
        calls: MutableList<String> = mutableListOf(),
    ) = PlayerCountPresenter(tournaments, players(registry), registrations(list, calls), DrawTournamentScheduleUseCase(), Logger.withTag("test"))

    private fun slots(count: Int, isTeams: Boolean = false) = (1..count).map { id ->
        TournamentPlayer(id = id, name = "Player $id", team = if (isTeams) (id - 1) / 4 + 1 else 0)
    }

    @Test
    fun loadsTheSlotsWithTheNamesOfTheirPeopleInOrder() = runTest {
        val tournaments = FakeTournamentRepository().apply {
            players = slots(20).reversed().map {
                when (it.id) {
                    1 -> it.copy(assignedEmaId = "10000001", displayName = "ANA LÓPEZ")
                    2 -> it.copy(assignedEmaId = "10000002")
                    else -> it
                }
            }
        }
        val registry = listOf(Player(emaId = "10000002", firstName = "Bo", lastName = "Berg"))
        val data = assertIs<AppResult.Success<PlayerCountData>>(presenter(tournaments, registry).load(individual)).value
        assertEquals((1..20).toList(), data.slots.map { it.id })
        assertEquals("ANA LÓPEZ", data.slots[0].name)
        assertEquals("BO BERG", data.slots[1].name.uppercase())
        assertEquals("Player 3", data.slots[2].name)
        assertNull(data.slots[2].emaId)
        assertEquals(emptyList(), data.teams)
        assertEquals(emptyList(), data.waiting)
    }

    @Test
    fun loadsTheTeamsOfATeamTournamentAndTheWaitingListOfOneWithRegistrations() = runTest {
        val teams = (1..5).map { TournamentTeam(it, "Team $it", (1..4).map { slot -> (it - 1) * 4 + slot }) }
        val tournaments = FakeTournamentRepository().apply {
            players = slots(20, isTeams = true)
            this.teams = teams.reversed()
        }
        val list = AdminRegistrations(
            settings = RegistrationSettings(),
            isTeams = true,
            drawPending = false,
            registrations = listOf(
                AdminRegistration("20000002", "Second", "ES", RegistrationStatus.WAITING, 2),
                AdminRegistration("20000009", "", "ES", RegistrationStatus.WAITING, 1),
                AdminRegistration("20000003", "Confirmed", "ES", RegistrationStatus.CONFIRMED, 1),
            ),
            teams = emptyList(),
        )
        val tournament = individual.copy(isTeams = true, registration = RegistrationSettings())
        val data = assertIs<AppResult.Success<PlayerCountData>>(presenter(tournaments, list = list).load(tournament)).value
        assertEquals((1..5).toList(), data.teams.map { it.id })
        assertEquals(listOf("20000009" to "20000009", "20000002" to "Second"), data.waiting.map { it.emaId to it.name })
    }

    @Test
    fun aTournamentWithoutRegistrationsDoesNotAskForThem() = runTest {
        val calls = mutableListOf<String>()
        val tournaments = FakeTournamentRepository().apply { players = slots(16) }
        assertIs<AppResult.Success<PlayerCountData>>(presenter(tournaments, calls = calls).load(individual.copy(numPlayers = 16)))
        assertEquals(emptyList(), calls)
    }

    @Test
    fun aFailedLoadGivesItsError() = runTest {
        val tournaments = FakeTournamentRepository().apply { failPlayers = true }
        assertIs<AppResult.Failure>(presenter(tournaments).load(individual))
        val withRegistrations = FakeTournamentRepository().apply { players = slots(16) }
        val failed = presenter(withRegistrations, list = null).load(individual.copy(registration = RegistrationSettings()))
        assertEquals(AppError.Network, assertIs<AppResult.Failure>(failed).error)
        val tablesFail = FakeTournamentRepository().apply {
            players = slots(16)
            failTableLists = setOf(null)
        }
        assertIs<AppResult.Failure>(presenter(tablesFail).load(individual.copy(numPlayers = 16)))
        val teamsFail = FakeTournamentRepository().apply {
            players = slots(16, isTeams = true)
            failTeams = true
        }
        assertIs<AppResult.Failure>(presenter(teamsFail).load(individual.copy(numPlayers = 16, isTeams = true)))
    }

    private fun countSlots(count: Int, isTeams: Boolean = false) = slots(count, isTeams).map { PlayerCountSlot(it.id, it.name, null, it.team) }

    @Test
    fun aDrawThatCannotBeCalculatedSendsNothing() = runTest {
        val tournaments = FakeTournamentRepository().apply { writesSucceed = true }
        val result = presenter(tournaments).change(individual.copy(numRounds = 0), countSlots(20), 16, listOf(5, 6, 7, 8), emptyList()) {}
        assertIs<AppError.Unexpected>(assertIs<AppResult.Failure>(result).error)
        assertNull(tournaments.playerCountRequest)
    }

    @Test
    fun sendsAValidDrawForTheNewNumberWithTheChoiceOfTheOrganizer() = runTest {
        val tournaments = FakeTournamentRepository().apply { writesSucceed = true }
        var progressCalls = 0
        val result = presenter(tournaments).change(individual, countSlots(20), 16, listOf(5, 6, 7, 8), emptyList()) { progressCalls++ }
        assertEquals(16, assertIs<AppResult.Success<PlayerCountOutcome>>(result).value.tournament.numPlayers)
        val request = tournaments.playerCountRequest!!
        assertEquals("t1", request.tournamentId)
        // The people who stay keep their numbers: 9 is still 9, and 5 to 8 are a gap.
        val staying = (1..4).toList() + (9..20)
        assertEquals(staying, request.players.map { it.id }.sorted())
        assertEquals(listOf(5, 6, 7, 8), request.removedSlotIds)
        assertEquals(3 * 4, request.tables.size)
        assertTrue(request.numTries > 0)
        request.tables.groupBy { it.roundId }.values.forEach { round ->
            assertEquals(staying, round.flatMap { it.playerIds }.sorted(), "Every player plays once per round")
            assertEquals((1..4).toList(), round.map { it.tableId }.sorted(), "Tables 1 to 4 in each round")
        }
        val pairs = request.tables.flatMap { table -> table.playerIds.flatMap { a -> table.playerIds.filter { it > a }.map { a to it } } }
        assertEquals(pairs.size, pairs.toSet().size, "Two players never meet twice")
    }

    @Test
    fun aTeamTournamentGetsADrawWithTeamsOfFour() = runTest {
        val tournaments = FakeTournamentRepository().apply { writesSucceed = true }
        val tournament = individual.copy(isTeams = true, numPlayers = 16, numRounds = 2)
        presenter(tournaments).change(tournament, countSlots(16, isTeams = true), 20, emptyList(), listOf("30000001")) {}
        val request = tournaments.playerCountRequest!!
        assertEquals(listOf("30000001"), request.waitingEmaIds)
        assertEquals(List(5) { 4 }, request.players.groupBy { it.team }.values.map { it.size })
        // The teams that stay keep their slots; the new team 5 gets the slots 17 to 20.
        (1..16).forEach { id -> assertEquals((id - 1) / 4 + 1, request.players.first { it.id == id }.team) }
        assertEquals((17..20).toList(), request.players.filter { it.team == 5 }.map { it.id })
        request.tables.forEach { table ->
            val teams = table.playerIds.map { id -> request.players.first { it.id == id }.team }
            assertEquals(4, teams.toSet().size, "Two players of one team never share a table")
        }
    }

    /** Whole teams 2 and 4 leave: teams 1, 3 and 5 keep their numbers and their four slots. */
    @Test
    fun teamsThatStayKeepTheirNumbersAndSlots() = runTest {
        val tournaments = FakeTournamentRepository().apply { writesSucceed = true }
        val tournament = individual.copy(isTeams = true, numPlayers = 24, numRounds = 3)
        val removed = (5..8).toList() + (13..16)
        presenter(tournaments).change(tournament, countSlots(24, isTeams = true), 16, removed, emptyList()) {}
        val request = tournaments.playerCountRequest!!
        val expected = (1..4) + (9..12) + (17..24)
        assertEquals(expected.toList(), request.players.map { it.id }.sorted())
        request.players.forEach { assertEquals((it.id - 1) / 4 + 1, it.team) }
        request.tables.forEach { table ->
            assertEquals(4, table.playerIds.map { id -> (id - 1) / 4 }.toSet().size, "Four teams at each table")
        }
    }

    /** Round 1 played by groups of 4 in slot order, with a hand on every table. */
    private fun FakeTournamentRepository.playedRound1(players: Int = 20) = (1..players / 4).forEach { table ->
        seed(syncTable(roundId = 1, tableId = table, eastScore = "10").copy(playerIds = (1..4).map { (table - 1) * 4 + it }), syncHands("10"))
    }

    @Test
    fun loadsTheRoundsPlayedAndLeavesOutThePeopleWhoLeftBefore() = runTest {
        val tournaments = FakeTournamentRepository().apply {
            players = slots(24).map { if (it.id > 20) it.copy(withdrawal = PlayerWithdrawal(fromRound = 2)) else it }
            playedRound1()
        }
        val data = assertIs<AppResult.Success<PlayerCountData>>(presenter(tournaments).load(individual)).value
        assertEquals((1..20).toList(), data.slots.map { it.id })
        assertEquals(2, data.firstRoundToDraw)
        assertTrue(data.duringTournament)
        assertEquals(5, data.played.size)
        assertEquals(PlayerCountDuring(2, data.played, keepResults = false), PlayerCountDuring.of(data, keepResults = false, teamPointsByRound = true))
        assertNull(PlayerCountDuring.of(data.copy(firstRoundToDraw = 1), keepResults = true, teamPointsByRound = true))
        assertTrue(PlayerCountDuring.of(data, keepResults = true, teamPointsByRound = true, sendEmails = true)!!.sendEmails)
        assertFalse(PlayerCountDuring.of(data, keepResults = true, teamPointsByRound = true)!!.sendEmails)
    }

    @Test
    fun duringTheTournamentOnlyTheRoundsLeftAreDrawnWithoutTheRivalsOfTheRoundsPlayed() = runTest {
        val tournaments = FakeTournamentRepository().apply {
            writesSucceed = true
            playedRound1()
        }
        val played = tournaments.summaries()
        val during = PlayerCountDuring(fromRound = 2, played = played, keepResults = false, teamPointsByRound = false)
        val result = presenter(tournaments).change(individual, countSlots(20), 16, listOf(5, 6, 7, 8), emptyList(), during = during) {}
        assertIs<AppResult.Success<PlayerCountOutcome>>(result)
        val request = tournaments.playerCountRequest!!
        assertEquals(2, request.fromRound)
        assertFalse(request.keepResults)
        assertFalse(request.teamPointsByRound)
        assertFalse(request.sendEmails)
        assertEquals(listOf(2, 3), request.tables.map { it.roundId }.distinct().sorted())
        assertEquals(8, request.tables.size)
        val pairs = (played + request.tables).flatMap { table ->
            table.playerIds.filter { it !in 5..8 }.let { ids -> ids.flatMap { a -> ids.filter { it > a }.map { a to it } } }
        }
        assertEquals(pairs.size, pairs.toSet().size, "Nobody meets a rival of round 1 again")
    }

    @Test
    fun duringTheTournamentTheEmailsGoOnlyWhenTheOrganizerAsks() = runTest {
        val tournaments = FakeTournamentRepository().apply {
            writesSucceed = true
            playedRound1()
        }
        val during = PlayerCountDuring(fromRound = 2, played = tournaments.summaries(), sendEmails = true)
        presenter(tournaments).change(individual, countSlots(20), 16, listOf(1, 2, 3, 4), emptyList(), during = during) {}
        val request = tournaments.playerCountRequest!!
        assertTrue(request.sendEmails)
        assertTrue(request.keepResults)
        assertTrue(request.teamPointsByRound)
    }

    @Test
    fun beforeTheFirstHandTheRequestCarriesNoChoiceOfTheTournamentInPlay() = runTest {
        val tournaments = FakeTournamentRepository().apply { writesSucceed = true }
        presenter(tournaments).change(individual, countSlots(20), 16, listOf(1, 2, 3, 4), emptyList()) {}
        val request = tournaments.playerCountRequest!!
        assertNull(request.fromRound)
        assertFalse(request.sendEmails)
        assertTrue(request.keepResults)
        assertTrue(request.teamPointsByRound)
    }

    @Test
    fun refusesAnInvalidNumberWithoutCallingTheServer() = runTest {
        val tournaments = FakeTournamentRepository().apply { writesSucceed = true }
        listOf(20, 18, 12).forEach { target ->
            val result = presenter(tournaments).change(individual, countSlots(20), target, emptyList(), emptyList()) {}
            assertEquals(RegistrationErrorCode.BAD_PLAYER_COUNT, (assertIs<AppResult.Failure>(result).error as AppError.Registration).code)
        }
        assertNull(tournaments.playerCountRequest)
    }

    @Test
    fun givesTheErrorOfTheServer() = runTest {
        val refused = AppError.Registration(RegistrationErrorCode.TOURNAMENT_STARTED)
        val tournaments = FakeTournamentRepository().apply { playerCountError = refused }
        val result = presenter(tournaments).change(individual, countSlots(20), 16, listOf(1, 2, 3, 4), emptyList()) {}
        assertEquals(refused, assertIs<AppResult.Failure>(result).error)
    }
}
