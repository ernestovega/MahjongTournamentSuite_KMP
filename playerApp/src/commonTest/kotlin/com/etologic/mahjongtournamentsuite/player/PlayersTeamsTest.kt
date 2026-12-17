package com.etologic.mahjongtournamentsuite.player

import com.etologic.mahjongtournamentsuite.domain.model.PlayerRanking
import com.etologic.mahjongtournamentsuite.domain.model.PlayerStatistics
import com.etologic.mahjongtournamentsuite.domain.model.TableResult
import com.etologic.mahjongtournamentsuite.domain.model.TeamRanking
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRankings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlayersTeamsTest {
    private fun result(round: Int, table: Int, position: Int, points: Double) = TableResult(
        roundId = round,
        tableId = table,
        seat = 1,
        position = position,
        score = 10 * position,
        points = points,
        hasHands = false,
    )

    @Test
    fun aPlayerOfTheTournamentGetsMeFirstAndAnyoneElseInfo() {
        assertEquals(listOf(MainTab.ME, MainTab.RANKING, MainTab.TABLES, MainTab.STATS, MainTab.INFO), MainTab.visible(plays = true))
        assertEquals(listOf(MainTab.INFO, MainTab.RANKING, MainTab.TABLES), MainTab.visible(plays = false))
        // A tournament opens on its first tab: Me for a player of the tournament, Info for anyone else.
        assertEquals(MainTab.ME, MainTab.start(MainTab.visible(plays = true)))
        assertEquals(MainTab.INFO, MainTab.start(MainTab.visible(plays = false)))
        // Five tabs at most, so a phone shows them all with their words; the own Stats only for a player of it.
        assertTrue(MainTab.visible(plays = true).size <= 5)
        assertTrue(MainTab.STATS !in MainTab.visible(plays = false))
    }

    @Test
    fun theStatisticsOfATeamJoinTheTablesOfItsPlayersInPlayOrder() {
        val players = listOf(
            PlayerStatistics(1, listOf(result(2, 1, 1, 4.0), result(1, 3, 2, 2.0))),
            PlayerStatistics(2, listOf(result(1, 1, 4, 0.0))),
            PlayerStatistics(3, listOf(result(1, 2, 1, 4.0))),
        )
        val team = teamStatistics(teamId = 7, members = setOf(1, 2), players = players)!!
        assertEquals(-7, team.playerId)
        assertEquals(listOf(1 to 1, 1 to 3, 2 to 1), team.results.map { it.roundId to it.tableId })
        assertEquals(6.0, team.totalPoints)
        assertNull(teamStatistics(teamId = 8, members = setOf(9), players = players))
    }

    @Test
    fun thePlayerSearchLooksAtTheNameTheCountryAndTheTeamWithoutAccents() {
        val row = PlayerListRow(slotId = 1, name = "José Pérez", country = "ESP", team = "Dragones", position = 1, mine = false)
        assertTrue(row.matches("jose"))
        assertTrue(row.matches("esp drag"))
        assertFalse(row.matches("ana"))
        assertTrue(row.matches("  "))
    }

    @Test
    fun thePlacesByRoundComeFromTheRankingAfterEachRound() {
        fun rankings(vararg players: Pair<Int, Int>) = TournamentRankings(
            players = players.map { (slot, position) -> PlayerRanking(position, slot, teamId = slot % 2, points = 0.0, score = 0) },
            teams = listOf(TeamRanking(players.size % 2 + 1, teamId = 1, points = 0.0, score = 0)),
            chickenHands = emptyList(),
            bestHands = emptyList(),
        )
        val byRound = mapOf(1 to rankings(1 to 2, 2 to 1), 2 to rankings(1 to 1, 2 to 2))
        assertEquals(mapOf(1 to 2, 2 to 1), byRound.placesOfPlayer(1))
        assertEquals(emptyMap(), byRound.placesOfPlayer(9))
        assertEquals(mapOf(1 to 1, 2 to 1), byRound.placesOfTeam(1))
        assertEquals(emptyMap(), byRound.placesOfTeam(5))
    }
}
