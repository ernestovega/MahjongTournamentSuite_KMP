package com.etologic.mahjongtournamentsuite.player

import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.TableHand
import com.etologic.mahjongtournamentsuite.domain.model.TableState
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRankings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlayerTournamentViewTest {
    private val tournament = Tournament(id = "t", name = "T", isTeams = false, numPlayers = 4, numRounds = 1)
    private val slots = listOf(
        TournamentPlayer(id = 1, name = "", team = 0, assignedEmaId = "10000001"),
        TournamentPlayer(id = 2, name = "", team = 0),
        TournamentPlayer(id = 3, name = "", team = 0),
        TournamentPlayer(id = 4, name = "", team = 0, assignedEmaId = "10000004"),
    )
    private val registry = listOf(Player(emaId = "10000001", firstName = "Eva", lastName = "Ruiz", country = "ESP"))
    private val rankings = TournamentRankings(emptyList(), emptyList(), emptyList(), emptyList())

    private fun table(tableId: Int, vararg seats: Int) = TableState(
        roundId = 1, tableId = tableId, playerIds = seats.toList(),
        playerEastId = seats[0].toString(), playerSouthId = seats[1].toString(),
        playerWestId = seats[2].toString(), playerNorthId = seats[3].toString(),
        playerEastScore = "", playerSouthScore = "", playerWestScore = "", playerNorthScore = "",
        isCompleted = false, useTotalsOnly = false,
    )

    @Test
    fun namesComeFromRegistryOrSlotNumber() {
        val view = buildPlayerTournamentView(tournament, slots, registry, emptyList(), rankings, myEmaId = null)

        assertEquals("EVA RUIZ", view.nameOf(1))
        assertEquals("Player 2", view.nameOf(2))
        assertEquals("Player 3", view.nameOf(3))
        // A slot with an EMA number that the registry does not hold shows the slot number too.
        assertEquals("Player 4", view.nameOf(4))
        assertEquals("-", view.nameOf(null))
    }

    @Test
    fun myTablesAreTheTablesWhereMySlotSits() {
        val tables = listOf(
            table(1, 1, 2, 3, 4) to emptyList<TableHand>(),
            table(2, 5, 6, 7, 8) to emptyList<TableHand>(),
        )

        val view = buildPlayerTournamentView(tournament, slots, registry, tables, rankings, myEmaId = "10000001")

        assertEquals(1, view.mySlotId)
        assertEquals(listOf(1), view.myTables.map { it.tableId })
    }

    @Test
    fun myTablesIncludeTablesWithoutSeatsUsingTheDraw() {
        val unseated = table(3, 1, 6, 7, 8).copy(
            playerEastId = "", playerSouthId = "", playerWestId = "", playerNorthId = "",
        )
        val tables = listOf(unseated to emptyList<TableHand>(), table(4, 5, 6, 7, 8) to emptyList<TableHand>())

        val view = buildPlayerTournamentView(tournament, slots, registry, tables, rankings, myEmaId = "10000001")

        assertEquals(listOf(3), view.myTables.map { it.tableId })
        assertEquals(false, view.myTables.single().seatsAssigned)
        assertEquals(listOf(1, 6, 7, 8), view.myTables.single().playerSlots())
    }

    @Test
    fun aTableWithSomeSeatsSetTakesNoHands() {
        // An organizer cleared three seats of a table: only East keeps a player.
        val partly = table(5, 1, 2, 3, 4).copy(playerSouthId = "", playerWestId = "", playerNorthId = "")
        val view = buildPlayerTournamentView(tournament, slots, registry, listOf(partly to emptyList()), rankings, myEmaId = "10000001")
        val seated = view.myTables.single()

        assertEquals(false, seated.seatsAssigned)
        assertEquals(listOf(1, null, null, null), seated.seatIds())
        // The player still belongs to the table by the draw, but the table takes no hands without the four seats.
        assertEquals(listOf(1, 2, 3, 4), seated.playerSlots())
        assertEquals(false, view.canAddHands(seated, kotlinx.datetime.LocalDateTime(2026, 1, 1, 12, 0)))
    }

    @Test
    fun withoutEmaIdThereIsNoSlot() {
        val view = buildPlayerTournamentView(tournament, slots, registry, emptyList(), rankings, myEmaId = null)

        assertNull(view.mySlotId)
        assertEquals(emptyList(), view.myTables)
    }

    @Test
    fun teamTablesAreTheTablesWhereAMemberOfMyTeamSits() {
        val teamSlots = listOf(
            TournamentPlayer(id = 1, name = "", team = 1, assignedEmaId = "10000001"),
            TournamentPlayer(id = 2, name = "", team = 2),
            TournamentPlayer(id = 3, name = "", team = 1),
            TournamentPlayer(id = 4, name = "", team = 2),
            TournamentPlayer(id = 5, name = "", team = 2),
            TournamentPlayer(id = 6, name = "", team = 2),
            TournamentPlayer(id = 7, name = "", team = 2),
            TournamentPlayer(id = 8, name = "", team = 2),
        )
        val tables = listOf(
            table(1, 1, 2, 4, 5) to emptyList<TableHand>(),
            table(2, 3, 6, 7, 8) to emptyList<TableHand>(),
            table(3, 2, 4, 5, 6) to emptyList<TableHand>(),
        )

        val view = buildPlayerTournamentView(
            tournament.copy(isTeams = true, numPlayers = 8), teamSlots, registry, tables, rankings, myEmaId = "10000001",
        )

        assertEquals(listOf(1, 2), view.teamTables.map { it.tableId })
        assertEquals(true, view.isTeammate(3))
        assertEquals(false, view.isTeammate(1))
        assertEquals(false, view.isTeammate(2))
    }

    @Test
    fun withoutTeamsThereAreNoTeamTables() {
        val tables = listOf(table(1, 1, 2, 3, 4) to emptyList<TableHand>())

        val view = buildPlayerTournamentView(tournament, slots, registry, tables, rankings, myEmaId = "10000001")

        assertEquals(emptyList(), view.teamTables)
    }

    @Test
    fun progressCountsFinishedAndOngoingTables() {
        val done = table(1, 1, 2, 3, 4).copy(isCompleted = true)
        val tables = listOf(done to emptyList<TableHand>(), table(2, 5, 6, 7, 8) to emptyList<TableHand>())

        val view = buildPlayerTournamentView(tournament, slots, registry, tables, rankings, myEmaId = null)

        // Each round counts the tables it has: round 1 has 2, one of them still open.
        assertEquals(TournamentProgress(0, 1, 1, 2, 0), view.progress)
    }
}
